package io.github.zoonone.toolshop.support;

import java.time.Duration;
import java.util.function.BooleanSupplier;

/** Playwright 단언으로 표현하기 어려운 조건(목록 전체가 응답과 같아질 때까지 등)을 기다린다. */
public final class Wait {

    private Wait() {
    }

    public static void until(String description, BooleanSupplier condition) {
        until(description, condition, Duration.ofSeconds(10));
    }

    /**
     * 단언이 통과할 때까지 다시 시도한다. 끝내 실패하면 마지막 단언 실패를 그대로 던져
     * '기대값 vs 실제값'이 리포트에 남게 한다. (화면 재계산, 서버 반영처럼 시간이 걸리는 확인에 사용)
     */
    public static void eventually(Runnable assertion) {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        AssertionError last;
        do {
            try {
                assertion.run();
                return;
            } catch (AssertionError e) {
                last = e;
            }
            sleep();
        } while (System.nanoTime() < deadline);
        throw last;
    }

    private static void sleep() {
        try {
            Thread.sleep(200);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    public static void until(String description, BooleanSupplier condition, Duration timeout) {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (System.nanoTime() < deadline) {
            if (condition.getAsBoolean()) {
                return;
            }
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            }
        }
        throw new AssertionError("시간 초과(" + timeout.toSeconds() + "초): " + description);
    }
}
