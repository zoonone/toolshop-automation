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

    /**
     * 준비 단계용: 수량을 입력란에 직접 적고(Detail AC7) 담기 버튼을 누른다.
     * +/− 버튼과 성공 알림은 각각 UI-04, UI-05에서 검증하므로, 여기서는 다른 경로를 써서
     * 그 기능의 결함이 장바구니·결제 케이스의 준비 단계까지 막지 않게 한다.
     * 담겼는지는 호출한 쪽에서 장바구니 배지 수량으로 확인한다.
     */
    public void addToCart(int quantity) {
        quantityInput().fill(String.valueOf(quantity));
        expect(quantityInput()).hasValue(String.valueOf(quantity));
        addToCartButton().click();
    }
}
