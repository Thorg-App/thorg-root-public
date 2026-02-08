# Structured Test Reporter - Implementation Plan Summary

## Overview

Add a structured test reporter to Kotlin's `AsgardDescribeSpec` that writes markdown files containing BDD-style hierarchical test results. This mirrors the TypeScript `StructuredTestReporter.mts` functionality.

## Key Design Decisions

1. **Extension-based Architecture**: Uses `TestCaseExtension` to collect results + `PostAfterSpecExtension` to write reports
2. **Opt-in Configuration**: New `enableStructuredTestReporter` config option (default: `false`)
3. **Output Location**: `.out/test-results/${ModuleName}/${SpecClassName}.test.result.md`
4. **Gitignore**: Already covered by existing `**/.out/` pattern

## Implementation Scope

### New Files to Create
```
asgardTestTools/src/commonMain/kotlin/com/asgard/testTools/describe_spec/structured_reporter/
    data/
        TestResultStatus.kt
        TestResultEntry.kt
        SpecTestResults.kt
        TestResultNode.kt
    TestResultCollector.kt
    StructuredTestReportWriter.kt

asgardTestTools/src/commonMain/kotlin/com/asgard/testTools/describe_spec/extensions/
    StructuredTestReporterExtension.kt
```

### Files to Modify
- `AsgardDescribeSpecConfig.kt` - Add config option
- `AsgardDescribeSpec.kt` - Wire up extension

### Test Files
```
asgardTestTools/src/jvmTest/kotlin/com/asgard/testTools/structured_reporter/
    TestResultCollectorTest.kt
    StructuredTestReportWriterTest.kt
    StructuredTestReporterIntegTest.kt
```

## Markdown Output Format

```markdown
# Test Results: MySpecTest

**Status:** PASSED
**Run at:** 2026-01-13T10:30:00Z
**Module:** thorgCore

---

## Failed Tests
(none)

---

## Test Results

- describe-1
  - context-A
    - [PASS] it should do X (12ms)
    - [PASS] it should do Y (5ms)
- describe-2
  - [PASS] it should do Z (3ms)
```

## Estimated Effort

- Data structures: 1 hour
- Core implementation: 2-3 hours
- Integration: 1 hour
- Testing: 2 hours
- **Total: ~6-7 hours**

## Risks

| Risk | Mitigation |
|------|------------|
| Kotest API changes | Pin version, defensive checks |
| Thread-safety | Use Mutex from kotlinx-coroutines |
| File write failures | Log warning, don't fail tests |

## Full Plan Location

See complete implementation plan at:
`.ai_out/structured-test-reporter-kotlin/IMPLEMENTATION_PLAN.md`
