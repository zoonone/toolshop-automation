package io.github.zoonone.toolshop.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * 상품 조회. 기대값을 코드에 박지 않고 실행 시점에 여기서 가져온다.
 * (공용 DB라 다른 이용자가 상품 정보를 바꿀 수 있기 때문)
 */
public class CatalogApi {

    private final ApiClient api;

    public CatalogApi(ApiClient api) {
        this.api = api;
    }

    public List<Product> page(int page) {
        var json = api.get("/products?page=" + page).requireStatus(200).json();
        List<Product> products = new ArrayList<>();
        json.path("data").forEach(node -> products.add(Product.from(node)));
        return products;
    }

    public List<Product> rentals() {
        var json = api.get("/products?is_rental=true").requireStatus(200).json();
        List<Product> products = new ArrayList<>();
        json.path("data").forEach(node -> products.add(Product.from(node)));
        return products;
    }

    /** 앞쪽 페이지부터 조건에 맞는 상품을 count개 찾는다. 모자라면 준비 단계 실패로 처리한다. */
    public List<Product> find(Predicate<Product> condition, int count) {
        List<Product> found = new ArrayList<>();
        for (int p = 1; p <= 6 && found.size() < count; p++) {
            page(p).stream().filter(condition).forEach(found::add);
        }
        if (found.size() < count) {
            throw new IllegalStateException("[준비 단계 실패] 조건에 맞는 상품이 " + count + "개 필요하지만 " + found.size() + "개뿐");
        }
        return found.subList(0, count);
    }
}
