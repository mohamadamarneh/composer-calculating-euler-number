# composer-calculating-euler-number

Java application that computes **Euler’s number** \(e\) to a **user-defined decimal precision**, with optional **parallel** summation, **benchmarking** of multiple algorithms, and detailed **logging** (timing, accuracy vs a high-precision reference, threading).

## Requirements

- **JDK 8+**
- **Apache Maven 3.x**

## Build

```bash
mvn compile
```

## Run

Default precision is **50** decimal places after the point.

```bash
mvn exec:java
```

Specify precision (example: **500** digits):

```bash
mvn exec:java -Dexec.args="500"
```

### Options

| Argument | Meaning |
|----------|---------|
| `<digits>` | Number of decimal places (1–200000). Default: **50**. |
| `--benchmark` / `-b` | Run a fair sequential benchmark: Taylor (sequential vs parallel sum), continued fraction, and Monte Carlo (only if precision ≤ 12). |
| `--concurrent-batch` / `-c` | Run several models concurrently (stress test; timings are not isolated). |

Examples:

```bash
mvn exec:java -Dexec.args="80 --benchmark"
mvn exec:java -Dexec.args="1000 -b"
```

## Algorithms

| Model | Notes |
|-------|--------|
| **Taylor series** \(\sum 1/n!\) | Primary method; terms built sequentially, sum optionally via **Fork/Join**. |
| **Continued fraction** | \(e = [2; 1,2,1,1,4,1,1,6,\ldots]\) via convergents. |
| **Monte Carlo** | \((1+1/n)^n\)-style estimate; **low precision only** (≤ 12 decimals), for contrast in benchmarks. |

Accuracy is checked against an embedded **reference** (about **1700** decimal digits). For digit counts beyond that, extend `EulerReference` if you need verification.

## Project layout

```
src/main/java/org/example/
  Main.java                 # CLI entry, logging
  euler/
    EulerComputation.java   # Taylor, continued fraction, Monte Carlo
    ParallelBigDecimalSum.java
    BenchmarkSuite.java
    EulerReference.java
    AccuracyVerifier.java
    ...
```

## License

No license file is included; add one in the repository if you plan to distribute the project.

## Repository

Remote: [github.com/mohamadamarneh/composer-calculating-euler-number](https://github.com/mohamadamarneh/composer-calculating-euler-number)
