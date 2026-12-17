package io.github.zoonone.toolshop.tests.api;

import io.github.zoonone.toolshop.base.ApiTestBase;
import io.github.zoonone.toolshop.client.ApiResult;
import io.github.zoonone.toolshop.client.Product;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 명세 확인 질문으로 남긴 항목을 '기대 동작'으로 적어 둔 테스트.
 * 답을 받기 전까지 기본 실행에서는 제외한다 (pom.xml excludedGroups=spec-question).
 * 실행: mvn test -Dgroups=spec-question -DexcludedGroups=
 */
@Tag("spec-question")
@DisplayName("명세 확인 질문")
class SpecQuestionTest extends ApiTestBase {

    @Test
    @DisplayName("Q4 품절 상품은 API로도 장바구니에 담을 수 없어야 한다")
    void outOfStockProductIsRejectedByApi() {
        Product soldOut = catalog.find(p -> !p.inStock() && !p.rental(), 1).getFirst();
        String cartId = carts.create();

        ApiResult result = carts.addItem(cartId, soldOut.id(), 1);

        assertThat(result.status())
                .as("화면은 품절 상품 담기를 막는다(Detail AC9). 서버도 막아야 하는가? → " + result)
                .isGreaterThanOrEqualTo(400);
    }
}
