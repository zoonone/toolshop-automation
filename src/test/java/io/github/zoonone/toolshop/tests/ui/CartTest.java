package io.github.zoonone.toolshop.tests.ui;

import io.github.zoonone.toolshop.base.UiTestBase;
import io.github.zoonone.toolshop.pages.CartPage;
import io.github.zoonone.toolshop.pages.Shopping;
import io.github.zoonone.toolshop.pages.Shopping.Added;
import io.github.zoonone.toolshop.support.Money;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static io.github.zoonone.toolshop.support.Expect.expect;
import static io.github.zoonone.toolshop.support.Wait.eventually;
import static org.assertj.core.api.Assertions.assertThat;

@Tag("ui")
@DisplayName("장바구니")
class CartTest extends UiTestBase {

    @Test
    @DisplayName("UI-07 행 합계는 수량 × 단가이고, 총액은 행 합계의 합이다")
    void lineTotalsAndCartTotal() {
        List<Added> added = Shopping.addPlainProducts(page, 2, 1);

        CartPage cart = new CartPage(page).open();
        expect(cart.rows()).hasCount(2);

        SoftAssertions softly = new SoftAssertions();
        BigDecimal expectedTotal = BigDecimal.ZERO;
        for (Added item : added) {
            CartPage.Row row = cart.read(item.name());
            BigDecimal expectedLine = Money.times(item.unitPrice(), item.quantity());
            softly.assertThat(row.quantity()).as(item.name() + " 수량").isEqualTo(item.quantity());
            softly.assertThat(row.unitPrice()).as(item.name() + " 단가(상세 화면 가격과 같아야 함)")
                    .isEqualByComparingTo(item.unitPrice());
            softly.assertThat(row.lineTotal()).as(item.name() + " 행 합계 = 수량 × 단가")
                    .isEqualByComparingTo(expectedLine);
            expectedTotal = expectedTotal.add(expectedLine);
        }
        // 친환경 할인(명세 확인 질문 Q6)이 표시되면 소계의 5%여야 하고, 총액은 그만큼 줄어든다.
        BigDecimal sum = expectedTotal;
        BigDecimal eco = cart.ecoDiscount().orElse(BigDecimal.ZERO);
        cart.ecoDiscount().ifPresent(shown -> softly.assertThat(shown).as("친환경 할인 = 소계의 5%")
                .isEqualByComparingTo(Money.percentOf(sum, 5)));
        softly.assertThat(cart.total()).as("총액 = 행 합계의 합 − 표시된 친환경 할인").isEqualByComparingTo(sum.subtract(eco));
        softly.assertAll();
    }

    @Test
    @DisplayName("UI-08 장바구니에서 수량을 바꾸면 확인 알림과 함께 행 합계·총액이 다시 계산된다")
    void changingQuantityRecalculates() {
        List<Added> added = Shopping.addPlainProducts(page, 1, 1);
        Added changed = added.get(0);
        Added unchanged = added.get(1);
        CartPage cart = new CartPage(page).open();
        expect(cart.rows()).hasCount(2);

        cart.changeQuantity(changed.name(), 3);

        expect(cart.toast(CartPage.QUANTITY_UPDATED)).isVisible();
        BigDecimal expectedLine = Money.times(changed.unitPrice(), 3);
        BigDecimal expectedTotal = expectedLine.add(unchanged.unitPrice());
        eventually(() -> {
            assertThat(cart.read(changed.name()).lineTotal()).as("바꾼 상품의 행 합계").isEqualByComparingTo(expectedLine);
            assertThat(cart.total()).as("총액(표시된 친환경 할인 반영)")
                    .isEqualByComparingTo(expectedTotal.subtract(cart.ecoDiscount().orElse(BigDecimal.ZERO)));
        });
    }

    @Test
    @DisplayName("UI-09 1개를 삭제하면 총액이 다시 계산되고, 마지막을 삭제하면 빈 장바구니가 된다")
    void deletingItemsUntilEmpty() {
        List<Added> added = Shopping.addPlainProducts(page, 1, 2);
        Added first = added.get(0);
        Added second = added.get(1);
        CartPage cart = new CartPage(page).open();
        expect(cart.rows()).hasCount(2);

        cart.delete(first.name());

        expect(cart.rows()).hasCount(1);
        BigDecimal remaining = Money.times(second.unitPrice(), second.quantity());
        eventually(() -> assertThat(cart.total()).as("남은 상품만의 총액(표시된 친환경 할인 반영)")
                .isEqualByComparingTo(remaining.subtract(cart.ecoDiscount().orElse(BigDecimal.ZERO))));

        cart.delete(second.name());

        cart.expectEmpty();
    }
}
