package io.github.zoonone.toolshop.support;

import java.security.SecureRandom;

/**
 * 공용 DB를 쓰는 대상이라 테스트 데이터는 실행할 때마다 새로 만든다.
 * 실제 개인정보는 쓰지 않고, 이메일은 예약 도메인(example.com)만 쓴다.
 */
public final class TestData {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String ALNUM = "abcdefghijkmnpqrstuvwxyz23456789";

    private TestData() {
    }

    public static String uniqueEmail() {
        return "toolshop.qa." + System.currentTimeMillis() + "." + random(6) + "@example.com";
    }

    /**
     * 대·소문자, 숫자, 특수문자를 모두 포함한 무작위 비밀번호.
     * 서버가 유출 비밀번호 목록과 대조하므로 고정 문자열을 쓰지 않는다.
     */
    public static String strongPassword() {
        return "Qa!" + random(10) + "7#Zk";
    }

    private static String random(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(ALNUM.charAt(RANDOM.nextInt(ALNUM.length())));
        }
        return sb.toString();
    }
}
