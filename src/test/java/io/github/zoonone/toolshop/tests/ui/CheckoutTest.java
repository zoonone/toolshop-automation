package io.github.zoonone.toolshop.tests.ui;

import io.github.zoonone.toolshop.base.UiTestBase;
import io.github.zoonone.toolshop.client.Account;
import io.github.zoonone.toolshop.pages.CartPage;
import io.github.zoonone.toolshop.pages.CheckoutPage;
import io.github.zoonone.toolshop.pages.LoginPage;
import io.github.zoonone.toolshop.pages.Shopping;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

import static io.github.zoonone.toolshop.support.Expect.expect;
import static org.assertj.core.api.Assertions.assertThat;

@Tag("ui")
@DisplayName("결제")
class CheckoutTest extends UiTestBase {

    @Test
    @DisplayName("UI-11 청구지 주소에서 City를 비우면 Proceed 버튼이 비활성이 된다")
    void emptyRequiredAddressFieldDisablesProceed() {
        CheckoutPage checkout = reachAddressStep();
        expect(checkout.addressProceedButton()).isEnabled();

        checkout.clearCity();

        expect(checkout.addressProceedButton()).isDisabled();
    }

    @Test
    @DisplayName("UI-12 신용카드 유효기간을 지난 달로 입력하면 미래 날짜 오류가 표시된다")
    void pastCardExpiryIsRejected() {
        CheckoutPage checkout = reachAddressStep();
        checkout.goToPayment();
        checkout.choosePayment("Credit Card");

        String lastMonth = YearMonth.now().minusMonths(1).format(DateTimeFormatter.ofPattern("MM/yyyy"));
        checkout.fillCreditCard("4111-1111-1111-1111", lastMonth, "123", "Qa Tester");

        expect(checkout.text(CheckoutPage.EXPIRY_IN_PAST)).isVisible();
    }

    @Test
    @DisplayName("UI-13 로그인 사용자가 착불로 결제하면 송장번호가 표시되고 장바구니가 비워진다")
    void cashOnDeliveryOrderEndToEnd() {
        CheckoutPage checkout = reachAddressStep();
        checkout.goToPayment();
        checkout.choosePayment("Cash on Delivery");

        String invoiceNumber = checkout.confirmOrder();

        assertThat(invoiceNumber).as("송장번호 형식").matches("INV-\\d+");
        expect(checkout.cartBadge()).isHidden();
    }

    /** 새 계정으로 로그인 → 상품 1개 담기 → 장바구니 → 로그인 확인 → 주소 단계까지 진행 */
    private CheckoutPage reachAddressStep() {
        Account account = accounts.createCustomer();
        new LoginPage(page).loginAs(account);
        Shopping.addPlainProducts(page, 1);

        CartPage cart = new CartPage(page).open();
        expect(cart.rows()).hasCount(1);
        cart.proceedButton().click();

        CheckoutPage checkout = new CheckoutPage(page);
        checkout.continueAsSignedIn();
        checkout.waitForPrefilledAddress();
        return checkout;
    }
}
