package io.github.zoonone.toolshop.support;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** 금액은 double 대신 BigDecimal(소수 둘째 자리)로만 비교한다. */
public final class Money {

    private Money() {
    }

    /** "$1,234.56", "- $6.10", "14.15" 같은 화면 문자열을 금액으로 읽는다. 부호는 버린다. */
    public static BigDecimal parse(String text) {
        String digits = text.replaceAll("[^0-9.]", "");
        if (digits.isEmpty()) {
            throw new IllegalArgumentException("금액을 읽을 수 없음: '" + text + "'");
        }
        return new BigDecimal(digits).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal of(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal times(BigDecimal unitPrice, int quantity) {
        return unitPrice.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal percentOf(BigDecimal amount, int percent) {
        return amount.multiply(BigDecimal.valueOf(percent))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }
}
