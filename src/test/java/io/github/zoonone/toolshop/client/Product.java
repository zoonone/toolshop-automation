package io.github.zoonone.toolshop.client;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.zoonone.toolshop.support.Money;

import java.math.BigDecimal;
import java.util.Set;

public record Product(String id, String name, BigDecimal price, boolean inStock, boolean rental, String co2Rating) {

    /** 장바구니 친환경 할인(명세 확인 질문 Q6)은 CO2 등급 A·B 상품을 친환경으로 센다. */
    private static final Set<String> ECO_RATINGS = Set.of("A", "B");

    public static Product from(JsonNode node) {
        return new Product(
                node.path("id").asText(),
                node.path("name").asText(),
                Money.of(node.path("price").asDouble()),
                node.path("in_stock").asBoolean(),
                node.path("is_rental").asBoolean(),
                node.path("co2_rating").asText(""));
    }

    public boolean ecoFriendly() {
        return ECO_RATINGS.contains(co2Rating);
    }

    /** 금액 검증용으로 쓰기 좋은 상품: 재고 있음, 대여 아님, 친환경 할인 대상 아님 */
    public boolean plainPurchasable() {
        return inStock && !rental && !ecoFriendly();
    }
}
