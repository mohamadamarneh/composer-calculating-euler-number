package org.example.euler;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveTask;

/**
 * Parallel divide-and-conquer sum of {@link BigDecimal} terms using {@link ForkJoinPool}.
 */
public final class ParallelBigDecimalSum extends RecursiveTask<BigDecimal> {

    private static final int SEQUENTIAL_THRESHOLD = 256;

    private final BigDecimal[] terms;
    private final int low;
    private final int high;

    public ParallelBigDecimalSum(BigDecimal[] terms, int low, int high) {
        this.terms = Objects.requireNonNull(terms);
        this.low = low;
        this.high = high;
    }

    public static BigDecimal sum(ForkJoinPool pool, BigDecimal[] terms) {
        if (terms.length == 0) {
            return BigDecimal.ZERO;
        }
        if (terms.length == 1) {
            return terms[0];
        }
        ParallelBigDecimalSum task = new ParallelBigDecimalSum(terms, 0, terms.length);
        return pool.invoke(task);
    }

    @Override
    protected BigDecimal compute() {
        int len = high - low;
        if (len <= SEQUENTIAL_THRESHOLD) {
            BigDecimal acc = BigDecimal.ZERO;
            for (int i = low; i < high; i++) {
                acc = acc.add(terms[i]);
            }
            return acc;
        }
        int mid = low + (len >>> 1);
        ParallelBigDecimalSum left = new ParallelBigDecimalSum(terms, low, mid);
        ParallelBigDecimalSum right = new ParallelBigDecimalSum(terms, mid, high);
        left.fork();
        BigDecimal r = right.compute();
        BigDecimal l = left.join();
        return l.add(r);
    }
}
