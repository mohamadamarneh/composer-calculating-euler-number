package org.example.euler;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ForkJoinPool;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Computes e using Taylor series (primary), continued fraction, or a Monte Carlo contrast.
 */
public final class EulerComputation {

    private static final Logger LOG = Logger.getLogger(EulerComputation.class.getName());

    private EulerComputation() {
    }

    /**
     * Taylor: e = Σ 1/n! — terms built sequentially; sum is parallel or sequential.
     *
     * @param decimalDigits digits after the decimal point
     * @param parallelSum   use {@link ForkJoinPool} to reduce partial sums when true
     */
    public static ComputationResult computeTaylor(
            int decimalDigits,
            boolean parallelSum,
            ForkJoinPool pool) {
        long t0 = System.nanoTime();
        Map<String, Long> steps = new LinkedHashMap<String, Long>();

        MathContext mc = new MathContext(Math.max(32, decimalDigits + 20), RoundingMode.HALF_EVEN);
        BigDecimal epsilon = BigDecimal.ONE.scaleByPowerOfTen(-(decimalDigits + 10));

        long tBuildStart = System.nanoTime();
        ArrayList<BigDecimal> termList = new ArrayList<BigDecimal>();
        termList.add(BigDecimal.ONE);
        BigDecimal term = BigDecimal.ONE;
        int n = 1;
        while (true) {
            term = term.divide(BigDecimal.valueOf(n), mc);
            if (term.abs().compareTo(epsilon) < 0) {
                break;
            }
            termList.add(term);
            if (n <= 8 || ((n & (n - 1)) == 0 && n > 0)) {
                BigDecimal partial = partialSum(termList, mc);
                LOG.log(Level.FINE, "[Taylor] n={0} partial sum (intermediate) ~ {1}",
                        new Object[]{n, partial.toPlainString()});
            }
            n++;
            if (n > decimalDigits + 200000) {
                throw new IllegalStateException("Taylor series did not converge within iteration cap");
            }
        }
        steps.put("taylor_build_terms", System.nanoTime() - tBuildStart);

        MathContext outMc = new MathContext(decimalDigits + 2, RoundingMode.HALF_EVEN);
        BigDecimal value;
        if (parallelSum && termList.size() > 1 && pool != null) {
            long tPar = System.nanoTime();
            BigDecimal[] arr = termList.toArray(new BigDecimal[termList.size()]);
            BigDecimal parallelSumResult = ParallelBigDecimalSum.sum(pool, arr);
            steps.put("taylor_parallel_sum", System.nanoTime() - tPar);
            value = parallelSumResult.round(outMc).setScale(decimalDigits, RoundingMode.HALF_EVEN);
        } else {
            long tSeq = System.nanoTime();
            value = partialSum(termList, mc).round(outMc).setScale(decimalDigits, RoundingMode.HALF_EVEN);
            steps.put("taylor_sequential_sum", System.nanoTime() - tSeq);
        }

        int terms = termList.size();
        long total = System.nanoTime() - t0;
        String poolInfo = parallelSum && pool != null
                ? "ForkJoinPool(parallelism=" + pool.getParallelism() + ", poolSize=" + pool.getPoolSize() + ")"
                : "sequential sum on thread " + Thread.currentThread().getName();

        int matched = AccuracyVerifier.countMatchingDecimalDigits(value, decimalDigits);
        LOG.log(Level.INFO, "Taylor finished: terms={0}, matching reference decimal digits={1}",
                new Object[]{terms, matched});

        ModelType model = parallelSum ? ModelType.TAYLOR_SERIES_PARALLEL_SUM : ModelType.TAYLOR_SERIES_SEQUENTIAL;
        return new ComputationResult(
                model,
                value,
                decimalDigits,
                total,
                terms,
                matched,
                steps,
                poolInfo,
                null);
    }

    private static BigDecimal partialSum(ArrayList<BigDecimal> termList, MathContext mc) {
        BigDecimal s = BigDecimal.ZERO;
        for (BigDecimal t : termList) {
            s = s.add(t);
        }
        return s;
    }

    /**
     * Continued fraction e = [2; 1,2,1, 1,4,1, 1,6,1, ...] via convergents h_n / k_n.
     */
    public static ComputationResult computeContinuedFraction(int decimalDigits) {
        long t0 = System.nanoTime();
        Map<String, Long> steps = new LinkedHashMap<String, Long>();

        MathContext mc = new MathContext(Math.max(32, decimalDigits + 24), RoundingMode.HALF_EVEN);

        long tConv = System.nanoTime();
        int maxDepth = Math.min(50000, Math.max(500, decimalDigits * 12));

        BigInteger hm2 = BigInteger.ZERO;
        BigInteger hm1 = BigInteger.ONE;
        BigInteger km2 = BigInteger.ONE;
        BigInteger km1 = BigInteger.ZERO;

        BigInteger h = null;
        BigInteger k = null;
        int lastI = 0;
        for (int i = 0; i <= maxDepth; i++) {
            int a = continuedCoefficient(i);
            h = BigInteger.valueOf(a).multiply(hm1).add(hm2);
            k = BigInteger.valueOf(a).multiply(km1).add(km2);
            hm2 = hm1;
            hm1 = h;
            km2 = km1;
            km1 = k;
            lastI = i;
            if (i > 0 && i <= 6) {
                BigDecimal approx = new BigDecimal(h).divide(new BigDecimal(k), mc);
                LOG.log(Level.INFO, "[ContinuedFraction] depth i={0} convergent ~ {1}",
                        new Object[]{i, approx.toPlainString()});
            } else if (i > 0 && i % 2000 == 0) {
                BigDecimal approx = new BigDecimal(h).divide(new BigDecimal(k), mc);
                LOG.log(Level.FINE, "[ContinuedFraction] depth i={0} convergent ~ {1}",
                        new Object[]{i, approx.toPlainString()});
            }
        }
        steps.put("cf_convergents", System.nanoTime() - tConv);

        BigDecimal value = new BigDecimal(h).divide(new BigDecimal(k), mc)
                .round(new MathContext(decimalDigits + 2, RoundingMode.HALF_EVEN))
                .setScale(decimalDigits, RoundingMode.HALF_EVEN);
        long total = System.nanoTime() - t0;

        int matched = AccuracyVerifier.countMatchingDecimalDigits(value, decimalDigits);
        String err = null;
        if (matched + 2 < Math.min(decimalDigits, EulerReference.referenceDecimalDigits())) {
            err = "Continued fraction depth may be insufficient for requested precision; matched "
                    + matched + " reference decimal digits (increase depth if needed).";
        }

        return new ComputationResult(
                ModelType.CONTINUED_FRACTION,
                value,
                decimalDigits,
                total,
                lastI + 1,
                matched,
                steps,
                Thread.currentThread().getName(),
                err);
    }

    /** a[0]=2; for i>=1 pattern (1, 2k, 1) with k = ceil(i/3). */
    private static int continuedCoefficient(int i) {
        if (i == 0) {
            return 2;
        }
        int r = i % 3;
        if (r == 1) {
            return 1;
        }
        if (r == 2) {
            return 2 * ((i + 1) / 3);
        }
        return 1;
    }

    /**
     * Monte Carlo style: average (1 + 1/n)^n for random large n — only for small digit counts.
     */
    public static ComputationResult computeMonteCarlo(int decimalDigits, int samples) {
        if (decimalDigits > 12) {
            return new ComputationResult(
                    ModelType.MONTE_CARLO,
                    null,
                    decimalDigits,
                    0,
                    0,
                    0,
                    new LinkedHashMap<String, Long>(),
                    "n/a",
                    "Monte Carlo is not applicable for high precision; use Taylor or continued fraction.");
        }
        long t0 = System.nanoTime();
        MathContext mc = new MathContext(decimalDigits + 5, RoundingMode.HALF_EVEN);
        java.util.concurrent.ThreadLocalRandom rnd = java.util.concurrent.ThreadLocalRandom.current();
        int nBase = Math.max(5000, 200000 / (decimalDigits + 1));
        BigDecimal sum = BigDecimal.ZERO;
        for (int i = 0; i < samples; i++) {
            int n = nBase + rnd.nextInt(nBase);
            BigDecimal base = BigDecimal.ONE.add(BigDecimal.ONE.divide(BigDecimal.valueOf(n), mc));
            BigDecimal approx = powBigDecimal(base, n, mc);
            sum = sum.add(approx);
        }
        BigDecimal value = sum.divide(BigDecimal.valueOf(samples), mc)
                .round(new MathContext(decimalDigits + 2, RoundingMode.HALF_EVEN))
                .setScale(decimalDigits, RoundingMode.HALF_EVEN);
        long total = System.nanoTime() - t0;
        int matched = AccuracyVerifier.countMatchingDecimalDigits(value, decimalDigits);
        Map<String, Long> steps = new LinkedHashMap<String, Long>();
        steps.put("mc_aggregate", total);
        return new ComputationResult(
                ModelType.MONTE_CARLO,
                value,
                decimalDigits,
                total,
                samples,
                matched,
                steps,
                Thread.currentThread().getName(),
                null);
    }

    private static BigDecimal powBigDecimal(BigDecimal base, int exp, MathContext mc) {
        BigDecimal r = BigDecimal.ONE;
        BigDecimal b = base;
        int e = exp;
        while (e > 0) {
            if ((e & 1) == 1) {
                r = r.multiply(b, mc);
            }
            b = b.multiply(b, mc);
            e >>>= 1;
        }
        return r;
    }
}
