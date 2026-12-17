package io.github.zoonone.toolshop.base;

import com.microsoft.playwright.Playwright;
import io.github.zoonone.toolshop.client.AccountApi;
import io.github.zoonone.toolshop.client.ApiClient;
import io.github.zoonone.toolshop.client.CartApi;
import io.github.zoonone.toolshop.client.CatalogApi;
import io.github.zoonone.toolshop.client.InvoiceApi;
import io.github.zoonone.toolshop.config.Target;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** API 테스트 공통 기반 (브라우저 없이 HTTP만 사용) */
public abstract class ApiTestBase {

    protected static final Target TARGET = Target.current();

    private static Playwright playwright;
    protected static ApiClient api;
    protected static AccountApi accounts;
    protected static CatalogApi catalog;
    protected static CartApi carts;
    protected static InvoiceApi invoices;

    @BeforeAll
    static void setUp() {
        // 버그 버전은 API 계약이 다른 구버전이라 API 테스트 대상이 아니다 (설계서 4장)
        assumeTrue(TARGET.hasV5Api(), "API 테스트는 v5 API 계약에서만 실행");
        playwright = Playwright.create();
        api = new ApiClient(playwright, TARGET.apiUrl());
        accounts = new AccountApi(api, TARGET);
        catalog = new CatalogApi(api);
        carts = new CartApi(api);
        invoices = new InvoiceApi(api);
    }

    @AfterAll
    static void tearDown() {
        if (api != null) {
            api.close();
        }
        if (playwright != null) {
            playwright.close();
        }
    }
}
