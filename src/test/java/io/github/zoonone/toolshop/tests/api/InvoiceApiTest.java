package io.github.zoonone.toolshop.tests.api;

import io.github.zoonone.toolshop.base.ApiTestBase;
import io.github.zoonone.toolshop.client.Account;
import io.github.zoonone.toolshop.client.ApiResult;
import io.github.zoonone.toolshop.client.Invoice;
import io.github.zoonone.toolshop.client.Product;
import io.github.zoonone.toolshop.support.Money;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("api")
@DisplayName("송장 API")
class InvoiceApiTest extends ApiTestBase {

    @Test
    @DisplayName("API-09 인증 없이 송장 목록을 요청하면 401")
    void invoicesRequireAuthentication() {
        ApiResult result = invoices.list(null);

        assertThat(result.status()).as(result.toString()).isEqualTo(401);
    }

    @Test
    @DisplayName("API-10 송장을 만들면 총액은 Σ(수량 × 단가)이고, 상세 라인이 장바구니와 같다")
    void invoiceTotalMatchesCart() {
        Account account = accounts.createCustomer();
        String token = accounts.token(account);
        List<Product> products = catalog.find(Product::plainPurchasable, 2);
        Map<Product, Integer> items = new LinkedHashMap<>();
        items.put(products.get(0), 2);
        items.put(products.get(1), 1);
        String cartId = carts.createWith(items);

        ApiResult created = invoices.createCashOnDelivery(token, account, cartId);

        assertThat(created.status()).as(created.toString()).isEqualTo(201);
        Invoice invoice = invoices.get(token, created.json().path("id").asText());
        BigDecimal expectedTotal = items.entrySet().stream()
                .map(e -> Money.times(e.getKey().price(), e.getValue()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(invoice.number()).as("송장번호 형식").matches("INV-\\d+");
        softly.assertThat(invoice.total()).as("총액").isEqualByComparingTo(expectedTotal);
        softly.assertThat(invoice.lines()).as("라인 수").hasSize(items.size());
        items.forEach((product, quantity) -> softly.assertThat(invoice.lines())
                .as(product.name() + " 라인")
                .anySatisfy(line -> {
                    assertThat(line.productId()).isEqualToIgnoringCase(product.id());
                    assertThat(line.quantity()).isEqualTo(quantity);
                    assertThat(line.unitPrice()).isEqualByComparingTo(product.price());
                }));
        softly.assertAll();
    }
}
