package io.github.zoonone.toolshop.client;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.zoonone.toolshop.support.Money;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public record Invoice(String id, String number, BigDecimal subtotal, BigDecimal total, List<Line> lines) {

    public record Line(String productId, String name, int quantity, BigDecimal unitPrice) {
    }

    public static Invoice from(JsonNode json) {
        List<Line> lines = new ArrayList<>();
        json.path("invoicelines").forEach(l -> lines.add(new Line(
                l.path("product_id").asText(),
                l.path("product").path("name").asText(),
                l.path("quantity").asInt(),
                Money.of(l.path("unit_price").asDouble()))));
        return new Invoice(
                json.path("id").asText(),
                json.path("invoice_number").asText(),
                Money.of(json.path("subtotal").asDouble()),
                Money.of(json.path("total").asDouble()),
                lines);
    }
}
