package io.github.zoonone.toolshop.client;

import com.fasterxml.jackson.databind.JsonNode;

/** API 응답 한 건. 실패 메시지에 요청·응답이 함께 찍히도록 원문(text)을 보관한다. */
public record ApiResult(String request, int status, String text, JsonNode json) {

    /** 준비 단계(테스트 대상이 아닌 호출)에서 쓰는 빠른 실패 검사 */
    public ApiResult requireStatus(int expected) {
        if (status != expected) {
            throw new IllegalStateException("[준비 단계 실패] " + request + " → 기대 " + expected
                    + ", 실제 " + status + "\n" + abbreviate(text));
        }
        return this;
    }

    @Override
    public String toString() {
        return request + " → " + status + " " + abbreviate(text);
    }

    private static String abbreviate(String s) {
        return s == null || s.length() <= 500 ? String.valueOf(s) : s.substring(0, 500) + "…";
    }
}
