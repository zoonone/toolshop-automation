package io.github.zoonone.toolshop.base;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.Tracing;
import com.microsoft.playwright.assertions.PlaywrightAssertions;
import io.github.zoonone.toolshop.client.AccountApi;
import io.github.zoonone.toolshop.client.ApiClient;
import io.github.zoonone.toolshop.config.Target;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * UI·하이브리드 테스트 공통 기반.
 * - 브라우저는 클래스당 1개, 컨텍스트(쿠키·저장소)는 테스트마다 새로 만든다 → 테스트 간 상태 공유 없음
 * - 실패한 테스트만 Playwright trace를 target/traces에 남긴다
 */
@ExtendWith(TraceOnFailure.class)
public abstract class UiTestBase {

    protected static final Target TARGET = Target.current();
    protected static final String BROWSER = System.getProperty("browser", "chromium");

    private static Playwright playwright;
    private static Browser browser;
    protected static ApiClient api;
    protected static AccountApi accounts;

    protected BrowserContext context;
    protected Page page;

    @BeforeAll
    static void launchBrowser() {
        playwright = Playwright.create();
        playwright.selectors().setTestIdAttribute("data-test");
        PlaywrightAssertions.setDefaultAssertionTimeout(10_000);
        boolean headless = Boolean.parseBoolean(System.getProperty("headless", "true"));
        browser = browserType().launch(new BrowserType.LaunchOptions().setHeadless(headless));
        api = new ApiClient(playwright, TARGET.apiUrl());
        accounts = new AccountApi(api, TARGET);
    }

    private static BrowserType browserType() {
        return switch (BROWSER) {
            case "chromium" -> playwright.chromium();
            case "firefox" -> playwright.firefox();
            case "webkit" -> playwright.webkit();
            default -> throw new IllegalArgumentException("지원하지 않는 browser: " + BROWSER);
        };
    }

    @BeforeEach
    void openContext() {
        // 영어 화면 고정(브라우저 언어 자동 감지 대비), 위치 정보 권한 없음(위치 기반 할인 배제)
        context = browser.newContext(new Browser.NewContextOptions()
                .setLocale("en-US")
                .setViewportSize(1366, 900));
        context.setDefaultTimeout(15_000);
        context.tracing().start(new Tracing.StartOptions().setScreenshots(true).setSnapshots(true));
        page = context.newPage();
    }

    /** TraceOnFailure가 테스트 직후(@AfterEach 전에) 호출한다. */
    void finishTrace(boolean failed, String testName) {
        if (failed) {
            printDiagnostics(testName);
            Path path = Paths.get("target", "traces", BROWSER, testName.replaceAll("[^A-Za-z0-9._-]", "_") + ".zip");
            context.tracing().stop(new Tracing.StopOptions().setPath(path));
        } else {
            context.tracing().stop();
        }
    }

    /** 실패 시점의 화면 상태를 콘솔에 남긴다 (trace를 열 수 없는 환경에서도 원인을 가늠하기 위해). */
    private void printDiagnostics(String testName) {
        try {
            String body = page.locator("body").innerText(new com.microsoft.playwright.Locator.InnerTextOptions().setTimeout(2_000));
            System.out.printf("[진단] %s | url=%s | title=%s%n[진단] 화면 텍스트: %s%n",
                    testName, page.url(), page.title(), abbreviate(body.replaceAll("\\s+", " "), 400));
        } catch (RuntimeException e) {
            System.out.printf("[진단] %s | url=%s | 화면을 읽지 못함: %s%n", testName, page.url(), e.getMessage());
        }
    }

    private static String abbreviate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max) + "…";
    }

    @AfterEach
    void closeContext() {
        if (context != null) {
            context.close();
        }
    }

    @AfterAll
    static void closeBrowser() {
        if (api != null) {
            api.close();
        }
        if (browser != null) {
            browser.close();
        }
        if (playwright != null) {
            playwright.close();
        }
    }
}
