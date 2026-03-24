package org.example;

import org.example.euler.BenchmarkSuite;
import org.example.euler.ComputationResult;
import org.example.euler.EulerComputation;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ForkJoinPool;
import java.util.logging.ConsoleHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Computes Euler's number e to a user-defined decimal precision with benchmarking and detailed logs.
 *
 * <p>Usage:
 * <pre>
 *   java -jar ... [decimalDigits] [--benchmark] [--concurrent-batch]
 * </pre>
 * {@code decimalDigits} defaults to 50. Flags run extra comparison benchmarks.
 */
public class Main {

    private static final int DEFAULT_DECIMAL_DIGITS = 1000;

    public static void main(String[] args) {
        configureLogging();

        int digits = DEFAULT_DECIMAL_DIGITS;
        boolean benchmark = true;
        boolean concurrentBatch = true;

        for (String a : args) {
            if ("--benchmark".equalsIgnoreCase(a) || "-b".equals(a)) {
                benchmark = true;
            } else if ("--concurrent-batch".equalsIgnoreCase(a) || "-c".equals(a)) {
                concurrentBatch = true;
            } else if (!a.startsWith("-")) {
                try {
                    digits = Integer.parseInt(a.trim());
                    if (digits < 1 || digits > 200_000) {
                        System.err.println("Digits must be between 1 and 200000; using default " + DEFAULT_DECIMAL_DIGITS);
                        digits = DEFAULT_DECIMAL_DIGITS;
                    }
                } catch (NumberFormatException e) {
                    System.err.println("Unrecognized argument: " + a);
                }
            }
        }

        Logger log = Logger.getLogger(Main.class.getName());
        log.info(String.format(Locale.US,
                "Euler e computation | requested decimal digits=%d | default if omitted=%d",
                digits, DEFAULT_DECIMAL_DIGITS));

        ForkJoinPool pool = new ForkJoinPool(
                Math.max(2, Runtime.getRuntime().availableProcessors() - 1));

        try {
            long wallStart = System.nanoTime();

            ComputationResult primary = EulerComputation.computeTaylor(digits, true, pool);
            logPrimaryResult(log, primary);

            if (benchmark) {
                List<ComputationResult> fair = BenchmarkSuite.runSequentialFair(digits, pool);
                BenchmarkSuite.logSummary(fair, digits);
            }

            if (concurrentBatch) {
                List<ComputationResult> concurrent = BenchmarkSuite.runConcurrentBatch(digits, pool);
                log.info("--- After concurrent batch (individual timings are not isolated) ---");
                BenchmarkSuite.logSummary(concurrent, digits);
            }

            long wallNs = System.nanoTime() - wallStart;
            log.info(String.format(Locale.US, "Total wall time (main + selected benchmarks): %.3f ms",
                    wallNs / 1_000_000.0));

            if (!benchmark && !concurrentBatch) {
                log.info("Tip: pass --benchmark to compare Taylor (seq/parallel), continued fraction, and Monte Carlo.");
            }
        } catch (Exception e) {
            log.log(Level.SEVERE, "Computation failed", e);
            System.exit(1);
        } finally {
            pool.shutdown();
        }
    }

    private static void logPrimaryResult(Logger log, ComputationResult r) {
        log.info("========== PRIMARY RESULT (Taylor + parallel sum) ==========");
        log.info("Model: " + r.getModel());
        if (r.getValue() != null) {
            log.info("e (approx) " + r.getValue().toPlainString());
        }
        log.info(String.format(Locale.US, "Total time: %.3f ms", r.getTotalNanos() / 1_000_000.0));
        log.info("Terms in series: " + r.getTermsUsed());
        log.info("Matching reference decimal digits: " + r.getMatchingReferenceDigits());
        log.info("Threading: " + r.getThreadSummary());
        for (java.util.Map.Entry<String, Long> e : r.getStepNanos().entrySet()) {
            log.info(String.format(Locale.US, "  Step [%s] = %.3f ms",
                    e.getKey(), e.getValue() / 1_000_000.0));
        }
        if (r.getErrorMessage() != null) {
            log.warning("Error: " + r.getErrorMessage());
        }
        log.info("===========================================================");
    }

    private static void configureLogging() {
        Logger root = Logger.getLogger("");
        root.setLevel(Level.INFO);
        for (java.util.logging.Handler h : root.getHandlers()) {
            root.removeHandler(h);
        }
        ConsoleHandler ch = new ConsoleHandler();
        ch.setLevel(Level.INFO);
        ch.setFormatter(new SimpleFormatter());
        root.addHandler(ch);
    }
}
