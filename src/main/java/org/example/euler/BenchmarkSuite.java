package org.example.euler;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Runs timed comparisons across models and optional concurrent benchmark batches.
 */
public final class BenchmarkSuite {

    private static final Logger LOG = Logger.getLogger(BenchmarkSuite.class.getName());

    private BenchmarkSuite() {
    }

    /**
     * Fair sequential timing: each model runs alone on the JVM for comparable wall-clock.
     */
    public static List<ComputationResult> runSequentialFair(int decimalDigits, ForkJoinPool pool) {
        List<ComputationResult> results = new ArrayList<ComputationResult>();
        LOG.info("=== Benchmark (fair sequential): decimalDigits=" + decimalDigits + " ===");

        results.add(EulerComputation.computeTaylor(decimalDigits, false, null));
        results.add(EulerComputation.computeTaylor(decimalDigits, true, pool));
        results.add(EulerComputation.computeContinuedFraction(decimalDigits));
        if (decimalDigits <= 12) {
            results.add(EulerComputation.computeMonteCarlo(decimalDigits, 400));
        } else {
            LOG.info("Skipping Monte Carlo (precision > 12 digits).");
        }
        return results;
    }

    /**
     * Runs multiple model tasks concurrently to stress parallelism (wall-clock not additive).
     */
    public static List<ComputationResult> runConcurrentBatch(int decimalDigits, ForkJoinPool pool) throws Exception {
        LOG.info("=== Benchmark (concurrent batch): decimalDigits=" + decimalDigits + " ===");
        ExecutorService exec = Executors.newFixedThreadPool(4);
        List<Future<ComputationResult>> futures = new ArrayList<Future<ComputationResult>>();
        futures.add(exec.submit(new Callable<ComputationResult>() {
            @Override
            public ComputationResult call() {
                return EulerComputation.computeTaylor(decimalDigits, false, null);
            }
        }));
        futures.add(exec.submit(new Callable<ComputationResult>() {
            @Override
            public ComputationResult call() {
                return EulerComputation.computeTaylor(decimalDigits, true, pool);
            }
        }));
        futures.add(exec.submit(new Callable<ComputationResult>() {
            @Override
            public ComputationResult call() {
                return EulerComputation.computeContinuedFraction(decimalDigits);
            }
        }));
        if (decimalDigits <= 12) {
            futures.add(exec.submit(new Callable<ComputationResult>() {
                @Override
                public ComputationResult call() {
                    return EulerComputation.computeMonteCarlo(decimalDigits, 200);
                }
            }));
        }

        List<ComputationResult> out = new ArrayList<ComputationResult>();
        for (Future<ComputationResult> f : futures) {
            try {
                out.add(f.get(30, TimeUnit.MINUTES));
            } catch (Exception e) {
                LOG.log(Level.SEVERE, "Concurrent model failed", e);
            }
        }
        exec.shutdown();
        exec.awaitTermination(1, TimeUnit.MINUTES);
        return out;
    }

    public static void logSummary(List<ComputationResult> results, int requestedDigits) {
        LOG.info("========== SUMMARY ==========");
        List<ComputationResult> sorted = new ArrayList<ComputationResult>(results);
        Collections.sort(sorted, new Comparator<ComputationResult>() {
            @Override
            public int compare(ComputationResult a, ComputationResult b) {
                return Long.compare(a.getTotalNanos(), b.getTotalNanos());
            }
        });

        int refCap = EulerReference.referenceDecimalDigits();
        LOG.info(String.format("Requested decimal digits: %d (reference available: %d)", requestedDigits, refCap));

        for (ComputationResult r : sorted) {
            if (r.hasError() && r.getValue() == null) {
                LOG.warning(String.format("[%s] SKIPPED/ERROR: %s", r.getModel(), r.getErrorMessage()));
                continue;
            }
            double ms = r.getTotalNanos() / 1_000_000.0;
            BigDecimal v = r.getValue();
            String digitsPerSec = ms > 0
                    ? String.format("%.1f", (Math.min(r.getMatchingReferenceDigits(), requestedDigits) / (ms / 1000.0)))
                    : "n/a";
            LOG.info(String.format(
                    "[%s] time=%.3f ms | terms/depth=%d | matched reference decimals=%d | velocity~%s correct-digits/s | thread=%s",
                    r.getModel(),
                    ms,
                    r.getTermsUsed(),
                    r.getMatchingReferenceDigits(),
                    digitsPerSec,
                    r.getThreadSummary()));
            if (v != null && requestedDigits <= 120) {
                LOG.info("  value=" + v.toPlainString());
            } else if (v != null) {
                String plain = v.toPlainString();
                int show = Math.min(plain.length(), 80);
                LOG.info("  value(prefix)=" + plain.substring(0, show) + "...");
            }
            if (r.getErrorMessage() != null && !r.getErrorMessage().isEmpty()) {
                LOG.warning("  note: " + r.getErrorMessage());
            }
            for (java.util.Map.Entry<String, Long> e : r.getStepNanos().entrySet()) {
                LOG.info(String.format("  step [%s] = %.3f ms", e.getKey(), e.getValue() / 1_000_000.0));
            }
        }

        if (!sorted.isEmpty()) {
            ComputationResult fastest = sorted.get(0);
            LOG.info(String.format("Fastest model: %s (%.3f ms)", fastest.getModel(), fastest.getTotalNanos() / 1_000_000.0));
        }
        LOG.info("=============================");
    }
}
