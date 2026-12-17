package io.github.zoonone.toolshop.tests.ui;

import com.microsoft.playwright.Locator;
import io.github.zoonone.toolshop.base.UiTestBase;
import io.github.zoonone.toolshop.pages.ProductDetailPage;
import io.github.zoonone.toolshop.pages.ProductListPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static io.github.zoonone.toolshop.support.Expect.expect;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

@Tag("ui")
@DisplayName("상품 상세")
class ProductDetailTest extends UiTestBase {

    @Test
    @DisplayName("UI-04 수량은 1에서 시작하고, 1에서 −를 눌러도 1이며, +를 누르면 2가 된다")
    void quantityBoundaries() {
        ProductListPage list = new ProductListPage(page).open();
        ProductDetailPage product = list.openProduct(list.purchasableCards().first());

        expect(product.quantityInput()).hasValue("1");
        product.decrease();
        expect(product.quantityInput()).hasValue("1");
        product.increase();
        expect(product.quantityInput()).hasValue("2");
    }

    @Test
    @DisplayName("UI-05 수량 3으로 담으면 성공 알림이 뜨고 장바구니 배지가 3이 된다")
    void addToCartShowsMessageAndBadge() {
        ProductListPage list = new ProductListPage(page).open();
        ProductDetailPage product = list.openProduct(list.purchasableCards().first());

        product.increase();
        product.increase();
        expect(product.quantityInput()).hasValue("3");
        product.addToCartButton().click();

        expect(product.toast(ProductDetailPage.ADDED_TO_CART)).isVisible();
        expect(product.cartBadge()).hasText("3");
    }

    @Test
    @DisplayName("UI-06 품절 상품은 상세 화면에서 담기 버튼이 비활성이고 'Out of stock'이 보인다")
    void outOfStockProductCannotBeAdded() {
        ProductListPage list = new ProductListPage(page).open();
        Locator soldOut = list.outOfStockCards();
        assumeTrue(soldOut.count() > 0, "전제 조건: 목록 1페이지에 품절 상품이 있어야 함");

        ProductDetailPage product = list.openProduct(soldOut.first());

        expect(product.outOfStockLabel()).isVisible();
        expect(product.addToCartButton()).isDisabled();
    }
}
