package io.github.zoonone.toolshop.tests.hybrid;

import io.github.zoonone.toolshop.base.UiTestBase;
import io.github.zoonone.toolshop.client.Cart;
import io.github.zoonone.toolshop.client.CartApi;
import io.github.zoonone.toolshop.client.CatalogApi;
import io.github.zoonone.toolshop.client.Product;
import io.github.zoonone.toolshop.pages.CartPage;
import io.github.zoonone.toolshop.support.Money;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static io.github.zoonone.toolshop.support.Expect.expect;
import static io.github.zoonone.toolshop.support.Wait.eventually;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * API로 장바구니를 준비하고 화면에서 확인하거나, 화면에서 바꾸고 API로 확인한다.
 * 화면 표시값과 서버 원본값이 계층 사이에서 어긋나지 않는지 본다.
 */
@Tag("hybrid")
@DisplayName("장바구니 화면 ↔ API 대조")
class CartConsistencyTest extends UiTestBase {

    private static final int COMBINATION_DISCOUNT = 15;

    private CatalogApi catalog;
    private CartApi carts;

    @BeforeEach
    void requireServerCart() {
        assumeTrue(TARGET.hasV5Api(), "서버 장바구니 API가 있는 v5에서만 실행");
        catalog = new CatalogApi(api);
        carts = new CartApi(api);
    }

    @Test
    @DisplayName("HY-01 API로 만든 장바구니를 화면에서 열면 수량·단가·행 합계·총액이 API 값과 같다")
    void uiShowsApiCart() {
        List<Product> products = catalog.find(Product::plainPurchasable, 2);
        Map<Product, Integer> items = new LinkedHashMap<>();
        items.put(products.get(0), 2);
        items.put(products.get(1), 3);
        String cartId = carts.createWith(items);
        Cart apiCart = carts.get(cartId);

        CartPage cart = openInBrowser(cartId);

        expect(cart.rows()).hasCount(apiCart.lines().size());
        SoftAssertions softly = new SoftAssertions();
        for (Cart.Line line : apiCart.lines()) {
            CartPage.Row row = cart.read(line.name());
            softly.assertThat(row.quantity()).as(line.name() + " 수량").isEqualTo(line.quantity());
            softly.assertThat(row.unitPrice()).as(line.name() + " 단가").isEqualByComparingTo(line.unitPrice());
            softly.assertThat(row.lineTotal()).as(line.name() + " 행 합계").isEqualByComparingTo(line.lineTotal());
        }
        softly.assertThat(cart.total()).as("화면 총액 vs API 소계").isEqualByComparingTo(apiCart.subtotal());
        softly.assertAll();
    }

    @Test
    @DisplayName("HY-02 화면에서 바꾼 수량이 서버 장바구니에 반영된다")
    void uiQuantityChangeIsPersisted() {
        Product product = catalog.find(Product::plainPurchasable, 1).getFirst();
        String cartId = carts.createWith(Map.of(product, 1));
        CartPage cart = openInBrowser(cartId);
        expect(cart.rows()).hasCount(1);

        cart.changeQuantity(product.name(), 5);

        expect(cart.toast(CartPage.QUANTITY_UPDATED)).isVisible();
        eventually(() -> assertThat(carts.get(cartId).line(product.id())).as("서버에 저장된 수량")
                .hasValueSatisfying(line -> assertThat(line.quantity()).isEqualTo(5)));
    }

    @Test
    @DisplayName("HY-03 대여+일반 상품 조합이면 15% 할인이 API·화면에 똑같이 적용되고, 대여 상품을 빼면 사라진다")
    void combinationDiscountMatchesAcrossLayers() {
        Product rental = catalog.rentals().getFirst();
        Product regular = catalog.find(Product::plainPurchasable, 1).getFirst();
        Map<Product, Integer> items = new LinkedHashMap<>();
        items.put(rental, 1);
        items.put(regular, 2);
        String cartId = carts.createWith(items);
        Cart apiCart = carts.get(cartId);

        assertThat(apiCart.additionalDiscountPercentage()).as("API 조합 할인율").isEqualTo(COMBINATION_DISCOUNT);

        CartPage cart = openInBrowser(cartId);
        expect(cart.rows()).hasCount(2);
        BigDecimal subtotal = apiCart.subtotal();
        BigDecimal discount = Money.percentOf(subtotal, COMBINATION_DISCOUNT);
        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(cart.subtotal()).as("화면 소계").hasValueSatisfying(v -> assertThat(v).isEqualByComparingTo(subtotal));
        softly.assertThat(cart.discount()).as("화면 할인액(15%)").hasValueSatisfying(v -> assertThat(v).isEqualByComparingTo(discount));
        softly.assertThat(cart.total()).as("화면 총액 = 소계 − 할인액").isEqualByComparingTo(subtotal.subtract(discount));
        softly.assertAll();

        // 화면에서 대여 상품을 빼면 할인 조건이 깨진다 → 화면과 서버 모두에서 할인이 사라져야 함
        cart.delete(rental.name());

        expect(cart.rows()).hasCount(1);
        BigDecimal regularOnly = Money.times(regular.price(), 2);
        eventually(() -> {
            assertThat(cart.discount()).as("화면 할인 행").isEmpty();
            assertThat(cart.total()).as("화면 총액").isEqualByComparingTo(regularOnly);
        });
        assertThat(carts.get(cartId).additionalDiscountPercentage()).as("API 조합 할인율").isNull();
    }

    /** 같은 출처의 페이지에서 sessionStorage에 장바구니 id를 넣고 장바구니 화면을 연다. */
    private CartPage openInBrowser(String cartId) {
        page.navigate(TARGET.url("/"));
        page.evaluate("id => sessionStorage.setItem('cart_id', id)", cartId);
        return new CartPage(page).open();
    }
}
