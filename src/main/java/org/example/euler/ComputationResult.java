package org.example.euler;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Outcome of one e computation run, including timing and optional per-iteration data.
 */
public final class ComputationResult {

    private final ModelType model;
    private final BigDecimal value;
    private final int requestedDecimalDigits;
    private final long totalNanos;
    private final int termsUsed;
    private final int matchingReferenceDigits;
    private final Map<String, Long> stepNanos;
    private final String threadSummary;
    private final String errorMessage;

    public ComputationResult(
            ModelType model,
            BigDecimal value,
            int requestedDecimalDigits,
            long totalNanos,
            int termsUsed,
            int matchingReferenceDigits,
            Map<String, Long> stepNanos,
            String threadSummary,
            String errorMessage) {
        this.model = model;
        this.value = value;
        this.requestedDecimalDigits = requestedDecimalDigits;
        this.totalNanos = totalNanos;
        this.termsUsed = termsUsed;
        this.matchingReferenceDigits = matchingReferenceDigits;
        this.stepNanos = stepNanos != null ? Collections.unmodifiableMap(new LinkedHashMap<String, Long>(stepNanos)) : Collections.<String, Long>emptyMap();
        this.threadSummary = threadSummary;
        this.errorMessage = errorMessage;
    }

    public ModelType getModel() {
        return model;
    }

    public BigDecimal getValue() {
        return value;
    }

    public int getRequestedDecimalDigits() {
        return requestedDecimalDigits;
    }

    public long getTotalNanos() {
        return totalNanos;
    }

    public int getTermsUsed() {
        return termsUsed;
    }

    public int getMatchingReferenceDigits() {
        return matchingReferenceDigits;
    }

    public Map<String, Long> getStepNanos() {
        return stepNanos;
    }

    public String getThreadSummary() {
        return threadSummary;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public boolean hasError() {
        return errorMessage != null && !errorMessage.isEmpty();
    }
}
