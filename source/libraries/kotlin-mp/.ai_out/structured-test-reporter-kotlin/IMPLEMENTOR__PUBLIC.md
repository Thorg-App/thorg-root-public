# IMPLEMENTOR Public Summary - Structured Test Reporter

## Feature Summary

Implemented a structured test reporter for `AsgardDescribeSpec` that generates human-readable markdown test reports.

## Usage

Enable the structured test reporter by setting the config flag:

```kotlin
class MyTest : AsgardDescribeSpec(
  {
    describe("my feature") {
      it("should work") {
        // test code
      }
    }
  },
  config = AsgardDescribeSpecConfig(enableStructuredTestReporter = true),
)
```

After the spec runs, a markdown report is written to:
`.out/test-results/{SpecClassName}.test.result.md`

## Output Format

```markdown
# Test Results: MyTest

**Status:** PASSED
**Run at:** 2025-01-13T12:00:00Z
**Duration:** 150ms
**Tests:** 3 passed, 0 failed, 0 skipped

---

## All Tests

- describe block A
  - context block
    - [PASS] test 1 (50ms)
    - [PASS] test 2 (50ms)
  - [PASS] test 3 (50ms)
```

If there are failures, a "Failed Tests" section is included with full paths and error messages.

## Files Created

| File | Description |
|------|-------------|
| `describe_spec/structured_reporter/data/TestResultStatus.kt` | Enum: PASSED, FAILED, SKIPPED |
| `describe_spec/structured_reporter/data/TestResultEntry.kt` | Single test result data |
| `describe_spec/structured_reporter/data/SpecTestResults.kt` | Aggregates results for spec |
| `describe_spec/structured_reporter/TestResultCollector.kt` | Thread-safe result collection |
| `describe_spec/structured_reporter/StructuredTestReportWriter.kt` | Markdown generation |
| `describe_spec/extensions/StructuredTestReporterExtension.kt` | Kotest extension |

## Tests

- `TestResultCollectorTest`: Tests data structures and aggregation logic
- `StructuredTestReportWriterTest`: Tests markdown generation format
- `StructuredTestReporterIntegTest`: Integration tests for file I/O

## Design Notes

1. **Opt-in Feature**: Disabled by default, enable via config
2. **Thread-safe**: Uses Mutex for concurrent test recording
3. **Flat Output**: All reports go to `.out/test-results/` (not module-based)
4. **Simple Status Model**: ERROR merged into FAILED (3 states total)
5. **Hierarchical Display**: Uses BDD structure tracking for indented output
