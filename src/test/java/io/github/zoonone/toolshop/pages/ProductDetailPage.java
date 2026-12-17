package io.github.zoonone.toolshop.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import io.github.zoonone.toolshop.support.Money;

import java.math.BigDecimal;

import static io.github.zoonone.toolshop.support.Expect.expect;

/** 상품 상세 화면 */
public class ProductDetailPage extends BasePage {

    public static final String ADDED_TO_CART = "Product added to shopping cart.";

    public ProductDetailPage(Page page) {
        super(page);
    }

    public Locator name() {
        return byTest("product-name");
    }

    public String productName() {
        return name().innerText().trim();
    }

    public BigDecimal unitPrice() {
        return Money.parse(byTest("unit-price").innerText());
    }

    public Locator quantityInput() {
        return byTest("quantity");
    }

    public int quantity() {
        return Integer.parseInt(quantityInput().inputValue().trim());
    }

    public void increase() {
        byTest("increase-quantity").click();
    }

    public void decrease() {
        byTest("decrease-quantity").click();
    }

    public Locator addToCartButton() {
        return byTest("add-to-cart");
    }

    public Locator outOfStockLabel() {
        return byTest("out-of-stock");
    }

    /** 담기 버튼을 누르고 성공 알림이 뜨는지 확인한다. */
    public void addToCart() {
        addToCartButton().click();
        expect(toast(ADDED_TO_CART)).isVisible();
    }

    /** 수량을 quantity로 맞춰 담는다 (+ 버튼만 사용, 기본값 1에서 시작). */
    public void addToCart(int quantity) {
        expect(quantityInput()).hasValue("1");
        for (int next = 2; next <= quantity; next++) {
            increase();
            expect(quantityInput()).hasValue(String.valueOf(next));
        }
        addToCart();
    }
}
