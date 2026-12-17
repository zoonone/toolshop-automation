package io.github.zoonone.toolshop.pages;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.SelectOption;
import io.github.zoonone.toolshop.support.Money;
import io.github.zoonone.toolshop.support.Wait;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import static io.github.zoonone.toolshop.support.Expect.expect;

/** 홈(상품 목록) 화면 */
public class ProductListPage extends BasePage {

    private static final ObjectMapper JSON = new ObjectMapper();
    /** 목록 조회 요청: v5는 QUERY /products(조건은 본문), 구버전은 GET /products?… */
    private static final Pattern LIST_REQUEST = Pattern.compile(".*/products(\\?.*)?$");

    public ProductListPage(Page page) {
        super(page);
    }

    public ProductListPage open() {
        open("/");
        expect(cards().first()).isVisible();
        return this;
    }

    public Locator cards() {
        return page.locator("a.card");
    }

    /**
     * 담을 수 있는 상품 카드. 친환경 할인(Q6)이 금액 검증에 끼어들지 않게 친환경 표시가 없는 카드를 우선 쓰고,
     * 그런 카드가 2개 미만이면(예: 모든 카드에 친환경 표시가 붙는 빌드) 재고 있는 카드 전체를 쓴다.
     */
    public Locator purchasableCards() {
        Locator inStock = cards().filter(new Locator.FilterOptions().setHasNot(byTest("out-of-stock")));
        Locator nonEco = inStock.filter(new Locator.FilterOptions().setHasNot(byTest("eco-badge")));
        return nonEco.count() >= 2 ? nonEco : inStock;
    }

    public Locator outOfStockCards() {
        return cards().filter(new Locator.FilterOptions().setHas(byTest("out-of-stock")));
    }

    public List<String> names() {
        return cards().locator("[data-test='product-name']").allInnerTexts().stream()
                .map(String::trim).toList();
    }

    public List<BigDecimal> prices() {
        return cards().locator("[data-test='product-price']").allInnerTexts().stream()
                .map(Money::parse).toList();
    }

    /**
     * 검색어를 제출하고, 서버가 돌려준 결과가 화면 목록에 그대로 그려질 때까지 기다린다.
     * @return 서버가 돌려준 결과 건수(1페이지)
     */
    public int search(String term) {
        byTest("search-query").fill(term);
        Response response = page.waitForResponse(
                r -> r.url().contains("/products/search"),
                () -> byTest("search-submit").click());
        return waitUntilGridShows(response);
    }

    /** 정렬 옵션을 화면 라벨로 고른다 (버전마다 내부 값 형식이 달라도 라벨은 같음). */
    public void sortBy(String label) {
        Response response = page.waitForResponse(
                r -> LIST_REQUEST.matcher(r.url()).matches(),
                () -> byTest("sort").selectOption(new SelectOption().setLabel(label)));
        waitUntilGridShows(response);
    }

    public ProductDetailPage openProduct(Locator card) {
        card.click();
        ProductDetailPage detail = new ProductDetailPage(page);
        expect(detail.name()).isVisible();
        return detail;
    }

    private int waitUntilGridShows(Response response) {
        List<String> expected = namesIn(response);
        Wait.until("화면 목록이 서버 응답(" + expected + ")과 같아짐", () -> names().equals(expected));
        return expected.size();
    }

    private static List<String> namesIn(Response response) {
        try {
            JsonNode data = JSON.readTree(response.text()).path("data");
            List<String> names = new ArrayList<>();
            data.forEach(p -> names.add(p.path("name").asText().trim()));
            return names;
        } catch (Exception e) {
            throw new IllegalStateException("상품 목록 응답을 읽을 수 없음: " + response.url(), e);
        }
    }
}
