package io.github.zoonone.toolshop.client;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.zoonone.toolshop.support.Money;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** 서버 장바구니(v5) 조회 결과 */
public record Cart(String id, Integer additionalDiscountPercentage, List<Line> lines) {

    public record Line(String productId, String name, int quantity, BigDecimal unitPrice, boolean rental) {
        public BigDecimal lineTotal() {
            return Money.times(unitPrice, quantity);
        }
    }

    public static Cart from(JsonNode json) {
        List<Line> lines = new ArrayList<>();
        json.path("cart_items").forEach(item -> lines.add(new Line(
                item.path("product_id").asText(),
                item.path("product").path("name").asText(),
                item.path("quantity").asInt(),
                Money.of(item.path("product").path("price").asDouble()),
                item.path("product").path("is_rental").asBoolean())));
        JsonNode discount = json.path("additional_discount_percentage");
        return new Cart(json.path("id").asText(), discount.isNumber() ? discount.asInt() : null, lines);
    }

    public BigDecimal subtotal() {
        return lines.stream().map(Line::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Optional<Line> line(String productId) {
        return lines.stream().filter(l -> l.productId().equalsIgnoreCase(productId)).findFirst();
    }
}
