package org.example.euler;

/**
 * Identifies a computation strategy for Euler's number.
 */
public enum ModelType {
    /** e = Σ 1/n! with optional parallel reduction of partial sums */
    TAYLOR_SERIES_PARALLEL_SUM,
    /** Same Taylor terms, single-threaded accumulation */
    TAYLOR_SERIES_SEQUENTIAL,
    /** Simple continued fraction e = [2; 1,2,1,1,4,1,1,6,...] */
    CONTINUED_FRACTION,
    /** Statistical estimate — low precision only (demonstration / contrast) */
    MONTE_CARLO
}
