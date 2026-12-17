package io.github.zoonone.toolshop.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import io.github.zoonone.toolshop.support.Money;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import static io.github.zoonone.toolshop.support.Expect.expect;

/** 결제 1단계: 장바구니 */
public class CartPage extends BasePage {

    public static final String QUANTITY_UPDATED = "Product quantity updated.";

    /** 화면 한 행을 읽은 값 */
    public record Row(String name, int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {
    }

    public CartPage(Page page) {
        super(page);
    }

    public CartPage open() {
        open("/checkout");
        return this;
    }

    public Locator rows() {
        return page.locator("tbody tr").filter(new Locator.FilterOptions().setHas(byTest("product-title")));
    }

    /** 상품명이 정확히 name인 행 ("Pliers"가 "Combination Pliers"에 걸리지 않게 앞에서부터 비교) */
    public Locator row(String name) {
        // 정규식은 브라우저(JavaScript)에서 평가되므로 Java 전용 Pattern.quote(\\Q…\\E) 대신 직접 이스케이프한다.
        Pattern exact = Pattern.compile("^[\\s\\u00a0]*" + escapeForJs(name) + "([\\s\\u00a0]|$)");
        return rows().filter(new Locator.FilterOptions().setHas(
                byTest("product-title").filter(new Locator.FilterOptions().setHasText(exact))));
    }

    private static String escapeForJs(String text) {
        return text.replaceAll("[\\\\^$.|?*+()\\[\\]{}]", "\\\\$0");
    }

    public List<Row> readRows() {
        return rows().all().stream().map(CartPage::read).toList();
    }

    public Row read(String name) {
        return read(row(name));
    }

    private static Row read(Locator row) {
        String title = row.getByTestId("product-title").innerText()
                .replace('\u00a0', ' ')
                .replaceAll("\\s*-\\d+%\\s*$", "")   // 할인 배지(-15%) 제거
                .split("\\R")[0].trim();
        int quantity = Integer.parseInt(row.getByTestId("product-quantity").inputValue().trim());
        BigDecimal price = Money.parse(row.getByTestId("product-price").innerText());
        BigDecimal line = Money.parse(row.getByTestId("line-price").innerText());
        return new Row(title, quantity, price, line);
    }

    public Locator totalCell() {
        return byTest("cart-total");
    }

    public BigDecimal total() {
        return Money.parse(totalCell().innerText());
    }

    public Optional<BigDecimal> subtotal() {
        return optionalMoney("cart-subtotal");
    }

    public Optional<BigDecimal> discount() {
        return optionalMoney("cart-discount");
    }

    /** 명세에 없는 친환경 할인 행(Q6). 표시될 때만 값이 있다. */
    public Optional<BigDecimal> ecoDiscount() {
        return optionalMoney("cart-eco-discount");
    }

    private Optional<BigDecimal> optionalMoney(String testId) {
        Locator cell = byTest(testId);
        return cell.count() == 0 ? Optional.empty() : Optional.of(Money.parse(cell.innerText()));
    }

    /** 수량을 바꾸고 입력란을 벗어나 변경(change) 이벤트를 일으킨다. */
    public void changeQuantity(String name, int quantity) {
        Locator input = row(name).getByTestId("product-quantity");
        input.fill(String.valueOf(quantity));
        input.press("Tab");
    }

    public void delete(String name) {
        row(name).locator(".btn-danger").click();
    }

    public Locator proceedButton() {
        return byTest("proceed-1");
    }

    /**
     * 빈 장바구니 상태. 명세 문구("Your shopping cart is empty")와 실제 문구가 달라(Q2)
     * 문구 대신 '상품 행·총액·진행 버튼이 모두 사라짐'으로 판정한다.
     */
    public void expectEmpty() {
        expect(rows()).hasCount(0);
        expect(totalCell()).hasCount(0);
        expect(proceedButton()).hasCount(0);
    }
}
