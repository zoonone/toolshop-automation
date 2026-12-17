package io.github.zoonone.toolshop.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.github.zoonone.toolshop.config.Target;

/**
 * 모든 페이지 객체의 공통 부분. 셀렉터는 data-test 속성만 쓴다
 * (UiTestBase에서 getByTestId가 data-test를 보도록 설정).
 */
public abstract class BasePage {

    protected final Page page;
    protected final Target target;

    protected BasePage(Page page) {
        this.page = page;
        this.target = Target.current();
    }

    protected void open(String route) {
        page.navigate(target.url(route));
    }

    protected Locator byTest(String id) {
        return page.getByTestId(id);
    }

    /** 버전마다 data-test 이름이 다른 필드(예: account_name ↔ account-name)를 한 번에 찾는다. */
    protected Locator byAnyTest(String... ids) {
        StringBuilder css = new StringBuilder();
        for (String id : ids) {
            if (!css.isEmpty()) {
                css.append(", ");
            }
            css.append("[data-test='").append(id).append("']");
        }
        return page.locator(css.toString()).first();
    }

    /** 화면 오른쪽 위에 뜨는 알림(toast) 중 해당 문구를 가진 것 */
    public Locator toast(String text) {
        return page.getByRole(AriaRole.ALERT).filter(new Locator.FilterOptions().setHasText(text));
    }

    public Locator cartBadge() {
        return byTest("cart-quantity");
    }

    /** 로그인 상태에서만 보이는 사용자 메뉴 (버전에 따라 nav-menu / nav-user-menu) */
    public Locator userMenu() {
        return byAnyTest("nav-menu", "nav-user-menu");
    }
}
