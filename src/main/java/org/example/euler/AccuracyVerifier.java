package org.example.euler;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Counts how many decimal places match the embedded high-precision reference when both
 * values are rounded with {@link RoundingMode#HALF_EVEN} to the same scale (standard for {@link BigDecimal}).
 */
public final class AccuracyVerifier {

    private AccuracyVerifier() {
    }

    /**
     * @param computed      computed value (already rounded to the requested display scale)
     * @param maxDigitsToCheck upper bound on decimal places to test (typically the user-requested precision)
     * @return largest d in {@code [1, maxDigitsToCheck]} such that {@code computed} and the reference agree
     *         when both are rounded to d decimal places with HALF_EVEN
     */
    public static int countMatchingDecimalDigits(BigDecimal computed, int maxDigitsToCheck) {
        BigDecimal ref = new BigDecimal(EulerReference.asString());
        int cap = Math.min(maxDigitsToCheck, EulerReference.referenceDecimalDigits());
        int match = 0;
        for (int d = 1; d <= cap; d++) {
            BigDecimal a = computed.setScale(d, RoundingMode.HALF_EVEN);
            BigDecimal b = ref.setScale(d, RoundingMode.HALF_EVEN);
            if (a.compareTo(b) != 0) {
                break;
            }
            match = d;
        }
        return match;
    }
}
