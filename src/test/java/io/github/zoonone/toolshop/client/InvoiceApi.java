package io.github.zoonone.toolshop.client;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public class InvoiceApi {

    private final ApiClient api;

    public InvoiceApi(ApiClient api) {
        this.api = api;
    }

    /** 착불(cash-on-delivery)로 송장을 만든다. 청구지는 계정 주소를 그대로 쓴다. */
    public ApiResult createCashOnDelivery(String token, Account account, String cartId) {
        Account.Address a = account.address();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("billing_street", a.street() + " " + a.houseNumber());
        body.put("billing_city", a.city());
        body.put("billing_state", a.state());
        body.put("billing_country", a.country());
        body.put("billing_postal_code", a.postalCode());
        body.put("payment_method", "cash-on-delivery");
        body.put("payment_details", Map.of());
        body.put("cart_id", cartId);
        return api.post("/invoices", body, token);
    }

    public ApiResult list(String token) {
        return api.get("/invoices?page=1", token);
    }

    public Invoice get(String token, String invoiceId) {
        return Invoice.from(api.get("/invoices/" + invoiceId, token).requireStatus(200).json());
    }

    /** 화면에 표시된 송장번호(INV-…)로 내 송장을 찾는다. */
    public Optional<Invoice> findByNumber(String token, String invoiceNumber) {
        for (var node : list(token).requireStatus(200).json().path("data")) {
            if (invoiceNumber.equals(node.path("invoice_number").asText())) {
                return Optional.of(get(token, node.path("id").asText()));
            }
        }
        return Optional.empty();
    }
}
