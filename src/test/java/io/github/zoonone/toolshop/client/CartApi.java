package io.github.zoonone.toolshop.client;

import java.util.Map;

/** v5 서버 장바구니 API */
public class CartApi {

    private final ApiClient api;

    public CartApi(ApiClient api) {
        this.api = api;
    }

    public String create() {
        return api.post("/carts", Map.of()).requireStatus(201).json().path("id").asText();
    }

    public ApiResult addItem(String cartId, String productId, int quantity) {
        return api.post("/carts/" + cartId, Map.of("product_id", productId, "quantity", quantity));
    }

    public ApiResult updateQuantity(String cartId, String productId, int quantity) {
        return api.put("/carts/" + cartId + "/product/quantity", Map.of("product_id", productId, "quantity", quantity));
    }

    public ApiResult remove(String cartId, String productId) {
        return api.delete("/carts/" + cartId + "/product/" + productId);
    }

    public Cart get(String cartId) {
        return Cart.from(api.get("/carts/" + cartId).requireStatus(200).json());
    }

    /** 준비 단계용: 장바구니를 만들고 상품을 담아 id를 돌려준다. */
    public String createWith(Map<Product, Integer> items) {
        String cartId = create();
        items.forEach((product, quantity) -> addItem(cartId, product.id(), quantity).requireStatus(200));
        return cartId;
    }
}
