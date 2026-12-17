package io.github.zoonone.toolshop.support;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.assertions.LocatorAssertions;
import com.microsoft.playwright.assertions.PageAssertions;
import com.microsoft.playwright.assertions.PlaywrightAssertions;

/**
 * 화면 판정은 Playwright의 자동 재시도 단언(expect)으로, 값 판정은 AssertJ(assertThat)로 나눈다.
 * 두 라이브러리의 assertThat 이름이 겹치지 않게 화면 쪽을 expect로 감쌌다.
 */
public final class Expect {

    private Expect() {
    }

    public static LocatorAssertions expect(Locator locator) {
        return PlaywrightAssertions.assertThat(locator);
    }

    public static PageAssertions expect(Page page) {
        return PlaywrightAssertions.assertThat(page);
    }
}
