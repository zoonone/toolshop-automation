package io.github.zoonone.toolshop.tests.hybrid;

import io.github.zoonone.toolshop.base.UiTestBase;
import io.github.zoonone.toolshop.client.Account;
import io.github.zoonone.toolshop.client.Invoice;
import io.github.zoonone.toolshop.client.InvoiceApi;
import io.github.zoonone.toolshop.pages.CartPage;
import io.github.zoonone.toolshop.pages.CheckoutPage;
import io.github.zoonone.toolshop.pages.LoginPage;
import io.github.zoonone.toolshop.pages.Shopping;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static io.github.zoonone.toolshop.support.Expect.expect;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

@Tag("hybrid")
@DisplayName("결제 화면 ↔ 송장 API 대조")
class CheckoutConsistencyTest extends UiTestBase {

    @Test
    @DisplayName("HY-04 화면에서 결제한 뒤 송장번호로 API를 조회하면 총액·라인이 결제 전 화면 장바구니와 같다")
    void invoiceMatchesCartShownBeforeCheckout() {
        assumeTrue(TARGET.hasV5Api(), "v5 송장 API에서만 실행");
        Account account = accounts.createCustomer();
        new LoginPage(page).loginAs(account);
        Shopping.addPlainProducts(page, 2, 1);

        CartPage cart = new CartPage(page).open();
        expect(cart.rows()).hasCount(2);
        BigDecimal totalOnScreen = cart.total();
        List<CartPage.Row> rowsOnScreen = cart.readRows();

        cart.proceedButton().click();
        CheckoutPage checkout = new CheckoutPage(page);
        checkout.continueAsSignedIn();
        checkout.waitForPrefilledAddress();
        checkout.goToPayment();
        checkout.choosePayment("Cash on Delivery");
        String invoiceNumber = checkout.confirmOrder();

        Invoice invoice = new InvoiceApi(api).findByNumber(accounts.token(account), invoiceNumber)
                .orElseThrow(() -> new AssertionError("화면의 송장번호 " + invoiceNumber + "가 내 송장 목록에 없음"));

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(invoice.total()).as("송장 총액 vs 결제 전 화면 총액").isEqualByComparingTo(totalOnScreen);
        softly.assertThat(invoice.lines()).as("송장 라인 수").hasSize(rowsOnScreen.size());
        for (CartPage.Row row : rowsOnScreen) {
            softly.assertThat(invoice.lines()).as(row.name() + " 라인").anySatisfy(line -> {
                assertThat(line.name()).isEqualTo(row.name());
                assertThat(line.quantity()).isEqualTo(row.quantity());
                assertThat(line.unitPrice()).isEqualByComparingTo(row.unitPrice());
            });
        }
        softly.assertAll();
    }
}
