# Argument Parsing Benchmark Results

## Overview

This benchmark compares the performance of parsing 4 command-line arguments using two approaches:
1. Manual loop-based parsing
2. JCommander library

## Implementation

- **Location**: `thorgSandbox/src/jvmMain/kotlin/com/benchmark/ArgParsingBenchmark.kt`
- **Dependencies**: Added JCommander 1.82 to `thorgSandbox.build.gradle.kts`
- **Benchmark Tool**: Using `BenchMarkerJVM` from `asgardTestTools`

## Test Configuration

- **Sample Arguments**: `--arg1 valueOne --arg2 valueTwo --arg3 valueThree --arg4 valueFour`
- **Iterations**: 200,000 measurement iterations
- **Warmup**: 20,000 warmup iterations

## Results

### Manual Loop Parsing
| Metric       | Value (nanos)   | Value (millis) |
|--------------|-----------------|----------------|
| Min          | 0               | 0.000          |
| P50 (Median) | 42              | 0.000          |
| P90          | 125             | 0.000          |
| P95          | 125             | 0.000          |
| P99          | 167             | 0.000          |
| Max          | 3,216,166       | 3.216          |
| **Total**    | **16,347,327**  | **16.347**     |

### JCommander Parsing
| Metric       | Value (micros)  | Value (millis) |
|--------------|-----------------|----------------|
| Min          | 4               | 0.004          |
| P50 (Median) | 4               | 0.004          |
| P90          | 8               | 0.008          |
| P95          | 9               | 0.009          |
| P99          | 11              | 0.011          |
| Max          | 3,682           | 3.682          |
| **Total**    | **1,048,986**   | **1048.986**   |

## Analysis

### Performance Comparison
- **Manual parsing median**: 42 nanoseconds
- **JCommander median**: 4 microseconds (4,000 nanoseconds)
- **Speed difference**: Manual parsing is approximately **95x faster** than JCommander

### Key Findings
1. Manual parsing is significantly faster for simple argument parsing
2. JCommander introduces substantial overhead due to reflection and object creation
3. For simple cases with few arguments, manual parsing is clearly superior
4. JCommander may be worth the performance cost for complex argument parsing scenarios with validation, help generation, etc.

## How to Run

```bash
cd /usr/local/workplace/thorg-root/source/libraries/kotlin-mp
./gradlew :thorgSandbox:jvmRun -PmainClass=com.benchmark.ArgParsingBenchmarkKt
```

## Conclusion

For the specific use case of parsing 4 simple string arguments, manual parsing provides significantly better performance. The choice between manual parsing and JCommander should consider:

- **Performance requirements**: Manual parsing for high-performance scenarios
- **Complexity**: JCommander for complex argument structures
- **Features needed**: JCommander provides validation, help generation, type conversion
- **Maintainability**: JCommander may be easier to maintain for complex cases 