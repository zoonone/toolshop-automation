package io.github.zoonone.toolshop.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Properties;

/**
 * 테스트 대상 버전 설정. {@code -Dtarget=v5|with-bugs}로 고른다.
 * 버전별 차이(라우팅 방식, API 계약)는 이 클래스 한 곳에서만 다룬다.
 */
public record Target(String name, String baseUrl, String apiUrl, Routing routing, ApiContract apiContract) {

    public enum Routing { PATH, HASH }

    /** v5: 서버 장바구니와 중첩 주소 / legacy: 장바구니 API가 없고 주소가 평면 구조 */
    public enum ApiContract { V5, LEGACY }

    private static final Target CURRENT = load(System.getProperty("target", "v5"));

    public static Target current() {
        return CURRENT;
    }

    static Target load(String name) {
        String file = "/targets/" + name + ".properties";
        try (InputStream in = Target.class.getResourceAsStream(file)) {
            if (in == null) {
                throw new IllegalArgumentException("알 수 없는 target: " + name + " (src/test/resources/targets 확인)");
            }
            Properties p = new Properties();
            p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            return new Target(
                    name,
                    p.getProperty("baseUrl"),
                    p.getProperty("apiUrl"),
                    Routing.valueOf(p.getProperty("routing").toUpperCase(Locale.ROOT)),
                    ApiContract.valueOf(p.getProperty("apiContract").toUpperCase(Locale.ROOT)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** 화면 경로를 버전에 맞는 URL로 바꾼다. "/checkout" → path: /checkout, hash: /#/checkout */
    public String url(String route) {
        String r = route.startsWith("/") ? route : "/" + route;
        return routing == Routing.HASH ? baseUrl + "/#" + r : baseUrl + r;
    }

    public boolean hasV5Api() {
        return apiContract == ApiContract.V5;
    }
}
