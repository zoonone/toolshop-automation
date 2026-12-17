package io.github.zoonone.toolshop.tests.api;

import io.github.zoonone.toolshop.base.ApiTestBase;
import io.github.zoonone.toolshop.client.Account;
import io.github.zoonone.toolshop.client.ApiResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("api")
@DisplayName("인증 API")
class AuthApiTest extends ApiTestBase {

    private static final String WRONG_PASSWORD = "Wrong!Pass123";

    @Test
    @DisplayName("API-01 회원가입은 201을 돌려주고, 응답 본문에 비밀번호가 없다")
    void registerReturnsCreatedWithoutPassword() {
        Account account = accounts.draft();

        ApiResult result = accounts.register(accounts.payloadFor(account, account.email()));

        assertThat(result.status()).as(result.toString()).isEqualTo(201);
        assertThat(result.json().path("email").asText()).isEqualTo(account.email());
        assertThat(result.json().has("password")).as("응답에 비밀번호 필드가 없어야 함").isFalse();
    }

    @Test
    @DisplayName("API-02 이미 가입된 이메일로 다시 가입하면 409")
    void duplicateEmailIsRejected() {
        Account existing = accounts.createCustomer();

        ApiResult result = accounts.register(accounts.payloadFor(accounts.draft(), existing.email()));

        assertThat(result.status()).as(result.toString()).isEqualTo(409);
    }

    @Test
    @DisplayName("API-03 로그인에 성공하면 bearer 토큰과 만료 시간을 받는다")
    void loginReturnsBearerToken() {
        Account account = accounts.createCustomer();

        ApiResult result = accounts.login(account.email(), account.password());

        assertThat(result.status()).as(result.toString()).isEqualTo(200);
        assertThat(result.json().path("token_type").asText()).isEqualToIgnoringCase("bearer");
        assertThat(result.json().path("access_token").asText()).isNotBlank();
        assertThat(result.json().path("expires_in").asInt()).isPositive();
    }

    @Test
    @DisplayName("API-04 비밀번호가 틀리면 401")
    void wrongPasswordIsUnauthorized() {
        Account account = accounts.createCustomer();

        ApiResult result = accounts.login(account.email(), WRONG_PASSWORD);

        assertThat(result.status()).as(result.toString()).isEqualTo(401);
    }

    @Test
    @DisplayName("API-05 3회 연속 실패 후 4번째 시도는 423이고, 잠긴 뒤에는 올바른 비밀번호도 423")
    void accountLocksAfterThreeFailures() {
        Account account = accounts.createCustomer();

        for (int attempt = 1; attempt <= 3; attempt++) {
            ApiResult failed = accounts.login(account.email(), WRONG_PASSWORD);
            assertThat(failed.status()).as(attempt + "번째 실패 → " + failed).isEqualTo(401);
        }
        ApiResult fourth = accounts.login(account.email(), WRONG_PASSWORD);
        ApiResult correct = accounts.login(account.email(), account.password());

        assertThat(fourth.status()).as("4번째 시도 → " + fourth).isEqualTo(423);
        assertThat(fourth.text()).contains("Account locked");
        assertThat(correct.status()).as("잠긴 뒤 올바른 비밀번호 → " + correct).isEqualTo(423);
    }
}
