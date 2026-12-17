package io.github.zoonone.toolshop.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.SelectOption;

import io.github.zoonone.toolshop.support.Wait;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static io.github.zoonone.toolshop.support.Expect.expect;

/** 결제 2~4단계: 로그인 확인 → 청구지 주소 → 결제 */
public class CheckoutPage extends BasePage {

    public static final String PAYMENT_SUCCESS = "Payment was successful";
    public static final String EXPIRY_IN_PAST = "Expiration date must be in the future.";
    private static final Pattern INVOICE_NUMBER = Pattern.compile("INV-\\d+");

    /** 우편번호 조회(v5) 응답 수. 주소가 자동으로 다시 채워지는 시점을 알기 위해 센다. */
    private final AtomicInteger postcodeLookups = new AtomicInteger();

    public CheckoutPage(Page page) {
        super(page);
        page.onResponse(response -> {
            if (response.url().contains("/postcode-lookup")) {
                postcodeLookups.incrementAndGet();
            }
        });
    }

    // ── 2단계: 로그인 확인 ─────────────────────────────

    /** 이미 로그인한 사용자는 바로 다음 단계로 넘어간다. */
    public void continueAsSignedIn() {
        Locator proceed = byTest("proceed-2");
        expect(proceed).isVisible();
        proceed.click();
    }

    // ── 3단계: 청구지 주소 ─────────────────────────────

    public Locator cityField() {
        return byTest("city");
    }

    public Locator addressProceedButton() {
        return byTest("proceed-3");
    }

    /**
     * 로그인 사용자의 주소가 미리 채워질 때까지 기다린다.
     * v5는 번지(house number)도 필수라(명세 확인 질문 Q3) 비어 있으면 채운다.
     * 또 v5는 주소가 채워지고 0.3초 뒤 우편번호 조회 결과로 거리·도시·주를 다시 채우므로(Q5),
     * 그 조회가 끝난 뒤에 다음 동작을 해야 입력이 덮어써지지 않는다.
     */
    public void waitForPrefilledAddress() {
        expect(cityField()).not().hasValue("");
        Locator houseNumber = byTest("house_number");
        if (houseNumber.count() == 0) {
            return; // 우편번호 자동 조회가 없는 버전
        }
        if (houseNumber.inputValue().isBlank()) {
            houseNumber.fill("12");
        }
        Wait.until("우편번호 조회 결과가 주소에 반영됨",
                () -> postcodeLookups.get() > 0 && byTest("postcode-lookup-loading").count() == 0);
    }

    public void clearCity() {
        cityField().fill("");
        cityField().press("Tab");
    }

    public void goToPayment() {
        expect(addressProceedButton()).isEnabled();
        addressProceedButton().click();
        expect(paymentMethod()).isVisible();
    }

    // ── 4단계: 결제 ───────────────────────────────────

    public Locator paymentMethod() {
        return byTest("payment-method");
    }

    /** 결제 수단을 화면 라벨로 고른다 (버전마다 option 값 형식이 다름). */
    public void choosePayment(String label) {
        paymentMethod().selectOption(new SelectOption().setLabel(label));
    }

    public void fillCreditCard(String number, String expiry, String cvv, String holder) {
        byAnyTest("credit_card_number", "credit-card-number").fill(number);
        Locator expiration = byAnyTest("expiration_date", "expiration-date");
        expiration.fill(expiry);
        expiration.press("Tab");
        byAnyTest("cvv").fill(cvv);
        byAnyTest("card_holder_name", "card-holder-name").fill(holder);
    }

    public Locator text(String text) {
        return page.getByText(text);
    }

    /** 결제 확인 → 주문 확정 후 화면에 표시된 송장번호를 돌려준다. */
    public String confirmOrder() {
        Locator finish = byTest("finish");
        expect(finish).isEnabled();
        finish.click();
        expect(text(PAYMENT_SUCCESS)).isVisible();
        finish.click();
        Locator confirmation = page.locator("#order-confirmation");
        expect(confirmation).containsText(INVOICE_NUMBER);
        Matcher m = INVOICE_NUMBER.matcher(confirmation.innerText());
        if (!m.find()) {
            throw new AssertionError("주문 확인 문구에서 송장번호를 찾지 못함: " + confirmation.innerText());
        }
        return m.group();
    }
}
