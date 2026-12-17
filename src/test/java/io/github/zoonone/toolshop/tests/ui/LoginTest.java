package io.github.zoonone.toolshop.tests.ui;

import io.github.zoonone.toolshop.base.UiTestBase;
import io.github.zoonone.toolshop.pages.LoginPage;
import io.github.zoonone.toolshop.support.TestData;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static io.github.zoonone.toolshop.support.Expect.expect;

@Tag("ui")
@DisplayName("로그인 화면")
class LoginTest extends UiTestBase {

    @Test
    @DisplayName("UI-10 잘못된 자격 증명으로 로그인하면 'Invalid email or password'가 표시된다")
    void invalidCredentialsShowError() {
        LoginPage login = new LoginPage(page).open();

        // 가입되지 않은 이메일을 써서, 실제 계정의 실패 횟수(잠금)에 영향을 주지 않는다
        login.submit(TestData.uniqueEmail(), TestData.strongPassword());

        expect(login.error()).containsText("Invalid email or password");
        expect(login.userMenu()).isHidden();
    }
}
