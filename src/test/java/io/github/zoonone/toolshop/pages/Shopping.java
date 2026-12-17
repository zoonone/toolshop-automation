package io.github.zoonone.toolshop.pages;

import com.microsoft.playwright.Page;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static io.github.zoonone.toolshop.support.Expect.expect;

/** 화면에서 상품을 담는 준비 동작 (UI만 쓰므로 정상·버그 버전 공통) */
public final class Shopping {

    /** 담은 상품. 단가는 상세 화면에 표시된 값이라 장바구니 검증의 기대값으로 쓴다. */
    public record Added(String name, BigDecimal unitPrice, int quantity) {
    }

    private Shopping() {
    }

    /**
     * 목록 1페이지의 담을 수 있는 상품을 앞에서부터 하나씩 열어 주어진 수량만큼 담는다.
     * 담을 때마다 장바구니 배지가 누적 수량과 같아질 때까지 기다린다(담김 여부를 알림 문구가 아니라 결과로 확인).
     */
    public static List<Added> addPlainProducts(Page page, int... quantities) {
        List<Added> added = new ArrayList<>();
        int cumulative = 0;
        for (int i = 0; i < quantities.length; i++) {
            ProductListPage list = new ProductListPage(page).open();
            ProductDetailPage product = list.openProduct(list.purchasableCards().nth(i));
            String name = product.productName();
            BigDecimal price = product.unitPrice();
            product.addToCart(quantities[i]);
            cumulative += quantities[i];
            expect(product.cartBadge()).hasText(String.valueOf(cumulative));
            added.add(new Added(name, price, quantities[i]));
        }
        return added;
    }
}
