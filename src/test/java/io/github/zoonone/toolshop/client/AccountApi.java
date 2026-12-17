package io.github.zoonone.toolshop.client;

import io.github.zoonone.toolshop.config.Target;
import io.github.zoonone.toolshop.support.TestData;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 회원가입·로그인. 버전마다 가입 요청 형식이 달라(v5는 주소 객체, legacy는 평면 필드)
 * 형식 차이는 여기서만 처리한다.
 */
public class AccountApi {

    private static final String COUNTRY = "NL";
    private static final String POSTAL_CODE = "1011AB";

    private final ApiClient api;
    private final Target target;

    public AccountApi(ApiClient api, Target target) {
        this.api = api;
        this.target = target;
    }

    /** 새 고객 계정을 만든다. 테스트마다 호출해 계정을 서로 공유하지 않는다. */
    public Account createCustomer() {
        Account account = draft();
        register(payloadFor(account, account.email())).requireStatus(201);
        return account;
    }

    /** 가입 요청 본문 (중복 이메일 시험처럼 이메일만 바꿔 다시 보낼 때 사용) */
    public Map<String, Object> payloadFor(Account account, String email) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("first_name", account.firstName());
        body.put("last_name", account.lastName());
        body.put("dob", "1995-05-05");
        body.put("phone", "0612345678");
        body.put("email", email);
        body.put("password", account.password());
        Account.Address a = account.address();
        if (target.hasV5Api()) {
            Map<String, Object> address = new LinkedHashMap<>();
            address.put("street", a.street());
            address.put("house_number", a.houseNumber());
            address.put("city", a.city());
            address.put("state", a.state());
            address.put("country", a.country());
            address.put("postal_code", a.postalCode());
            body.put("address", address);
        } else {
            body.put("address", a.street() + " " + a.houseNumber());
            body.put("city", a.city());
            body.put("state", a.state());
            body.put("country", a.country());
            body.put("postcode", a.postalCode());
        }
        return body;
    }

    public ApiResult register(Map<String, Object> body) {
        return api.post("/users/register", body);
    }

    public ApiResult login(String email, String password) {
        return api.post("/users/login", Map.of("email", email, "password", password));
    }

    /** 로그인해서 bearer 토큰을 받는다. v5 토큰은 5분 뒤 만료되므로 필요할 때마다 새로 받는다. */
    public String token(Account account) {
        return login(account.email(), account.password())
                .requireStatus(200)
                .json().path("access_token").asText();
    }

    /** 아직 가입하지 않은 계정 정보 (가입 API 자체를 시험할 때 사용) */
    public Account draft() {
        return new Account(TestData.uniqueEmail(), TestData.strongPassword(), "Qa", "Tester", address());
    }

    /**
     * v5는 송장을 만들 때 주소가 우편번호와 맞는지 검사한다.
     * 그래서 우편번호 조회 API가 돌려주는 도시·주(州)·거리명으로 주소를 맞춘다.
     */
    private Account.Address address() {
        if (!target.hasV5Api()) {
            return new Account.Address("Teststraat", "12", "Amsterdam", "Noord-Holland", COUNTRY, POSTAL_CODE);
        }
        ApiResult result = api.get("/postcode-lookup?country=" + COUNTRY + "&postcode=" + POSTAL_CODE);
        if (result.status() != 200) {
            // 우편번호 조회가 없는 빌드(구버전 이미지 등)에서는 주소 일치 검사도 없으므로 기본 주소를 쓴다.
            return new Account.Address("Teststraat", "12", "Amsterdam", "Noord-Holland", COUNTRY, POSTAL_CODE);
        }
        var lookup = result.json();
        return new Account.Address(
                lookup.path("street").asText("Teststraat"),
                "12",
                lookup.path("city").asText(),
                lookup.path("state").asText(),
                COUNTRY,
                POSTAL_CODE);
    }
}
