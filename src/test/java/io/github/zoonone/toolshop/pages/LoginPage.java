package io.github.zoonone.toolshop.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import io.github.zoonone.toolshop.client.Account;

import static io.github.zoonone.toolshop.support.Expect.expect;

public class LoginPage extends BasePage {

    public LoginPage(Page page) {
        super(page);
    }

    public LoginPage open() {
        open("/auth/login");
        expect(byTest("email")).isVisible();
        return this;
    }

    public void submit(String email, String password) {
        byTest("email").fill(email);
        byTest("password").fill(password);
        byTest("login-submit").click();
    }

    /** 화면에서 로그인하고, 사용자 메뉴가 보일 때까지 기다린다. */
    public void loginAs(Account account) {
        open();
        submit(account.email(), account.password());
        expect(userMenu()).isVisible();
    }

    public Locator error() {
        return byTest("login-error");
    }
}
