package io.github.zoonone.toolshop.tests.api;

import io.github.zoonone.toolshop.base.ApiTestBase;
import io.github.zoonone.toolshop.client.ApiResult;
import io.github.zoonone.toolshop.client.Cart;
import io.github.zoonone.toolshop.client.Product;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("api")
@DisplayName("장바구니 API")
class CartApiTest extends ApiTestBase {

    /**
     * 명세(Detail AC7)는 최대 999,999,999라고 적었지만 화면·API 모두 99가 상한이다(명세 확인 질문 Q1).
     * 구현 상한 99를 기준으로 경계 양쪽을 확인한다.
     */
    @ParameterizedTest(name = "수량 {0} → HTTP {1}")
    @CsvSource({"0, 422", "1, 200", "99, 200", "100, 422"})
    @DisplayName("API-06 장바구니 수량 경계값")
    void quantityBoundaries(int quantity, int expectedStatus) {
        Product product = catalog.find(Product::plainPurchasable, 1).getFirst();
        String cartId = carts.create();

        ApiResult result = carts.addItem(cartId, product.id(), quantity);

        assertThat(result.status()).as(result.toString()).isEqualTo(expectedStatus);
        Cart cart = carts.get(cartId);
        if (expectedStatus == 200) {
            assertThat(cart.line(product.id())).as("담긴 수량")
                    .hasValueSatisfying(line -> assertThat(line.quantity()).isEqualTo(quantity));
        } else {
            assertThat(cart.lines()).as("거부된 요청은 장바구니를 바꾸지 않아야 함").isEmpty();
        }
    }

    @Test
    @DisplayName("API-07 수량 변경(PUT) 결과가 장바구니 조회에 반영된다")
    void updatedQuantityIsPersisted() {
        Product product = catalog.find(Product::plainPurchasable, 1).getFirst();
        String cartId = carts.create();
        carts.addItem(cartId, product.id(), 1).requireStatus(200);

        ApiResult result = carts.updateQuantity(cartId, product.id(), 4);

        assertThat(result.status()).as(result.toString()).isEqualTo(200);
        assertThat(carts.get(cartId).line(product.id()))
                .hasValueSatisfying(line -> assertThat(line.quantity()).isEqualTo(4));
    }

    @Test
    @DisplayName("API-08 상품 삭제(DELETE)는 204이고, 장바구니 조회에서 사라진다")
    void removedProductDisappears() {
        List<Product> products = catalog.find(Product::plainPurchasable, 2);
        String cartId = carts.create();
        products.forEach(p -> carts.addItem(cartId, p.id(), 1).requireStatus(200));

        ApiResult result = carts.remove(cartId, products.get(0).id());

        assertThat(result.status()).as(result.toString()).isEqualTo(204);
        Cart cart = carts.get(cartId);
        assertThat(cart.line(products.get(0).id())).as("삭제한 상품").isEmpty();
        assertThat(cart.line(products.get(1).id())).as("남은 상품").isPresent();
    }
}
