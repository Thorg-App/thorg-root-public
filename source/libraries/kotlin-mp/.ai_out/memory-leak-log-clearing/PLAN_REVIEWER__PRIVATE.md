# Plan Reviewer Private Notes - Memory Leak Log Clearing

## Review Session: 2026-01-19

### Files Examined

1. `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/doc/ai_comm/memory-leak-log-clearing/plan.md`
2. `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/asgardTestTools/src/commonMain/kotlin/com/asgard/testTools/describe_spec/AsgardDescribeSpec.kt`
3. `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/noteUpdatesTest/endurance/util/enduranceUtils.kt`
4. `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCoreTestTools/src/commonMain/kotlin/com/thorg/sla/impl/ThorgSLA.kt`
5. `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/asgardTestTools/src/commonMain/kotlin/com/asgard/testTools/describe_spec/AsgardDescribeSpecConfig.kt`
6. `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/thorgCoreTestTools/src/jvmMain/kotlin/com/thorg/test/integsetup/describeSpec/ThorgKernelDescribeSpec.kt`
7. `/usr/local/workplace/mirror/thorg-root-mirror-2/source/libraries/kotlin-mp/asgardTestTools/src/jvmTest/kotlin/com/asgard/testTools/AsgardDescribeSpec__AutoFailOnError__Test.kt`

### Key Findings

#### Critical Bug in Plan

The plan's implementation has a control flow issue. When `verifyNoOutLinesAtOrAbove()` throws an exception, `clearOutLines()` is never called. This defeats the purpose of preventing memory leaks during endurance tests.

The plan's Test 1 actually documents this as expected behavior ("Verify lines are NOT cleared (error thrown before clear)"), but this is incorrect - in an endurance test scenario, you want to clear logs even if verification fails to prevent memory accumulation.

#### Class Hierarchy Verified

- `ThorgKernelDescribeSpec` extends `AsgardDescribeSpec`
- Both have private `config` fields
- `ThorgKernelDescribeSpec` passes its config down via `config = config.asgardDescribeSpecConfig`

#### Existing Similar Code

The `verifyLogErrorsIfConfiguredForIt` method (lines 161-172) is the right pattern to follow, but it doesn't clear logs either. It's only called at test end, not mid-test.

#### Test Pattern Reference

`AsgardDescribeSpec__AutoFailOnError__Test.kt` provides a good reference for how to test the new method. Key points:
- Uses `AsgardDescribeSpecConfig(afterTestLogLevelVerifyConfig = AfterTestLogLevelVerifyConfig.DontAutoVerify)`
- Manually clears and verifies within tests
- Uses `shouldThrow<Exception>` from Kotest

### Recommendations for Implementer

1. Use try/finally in `verifyAndClearLogs()`:
```kotlin
suspend fun verifyAndClearLogs() {
    try {
        if (config.afterTestLogLevelVerifyConfig is AfterTestLogLevelVerifyConfig.VerifyNoLinesAtOrAbove) {
            val logLevel = config.afterTestLogLevelVerifyConfig.autoVerifyNoOutLinesAtOrAbove!!
            verifyNoOutLinesAtOrAbove(logLevel)
        }
    } finally {
        clearOutLines()
    }
}
```

2. Test file should be named: `AsgardDescribeSpec__verifyAndClearLogs__Test.kt`

3. Consider whether 1100MB threshold is right - I would suggest implementing phases 1-2 first, running endurance tests, and then adjusting threshold based on observed data.

### Open Questions (Not Blockers)

1. Should there be a way to call `verifyAndClearLogs()` with a custom log level override? Current plan only uses config-based level. For endurance tests this is probably fine.

2. The plan doesn't address what happens if `clearOutLines()` itself fails. Unlikely but worth considering.

### Verdict Rationale

Marked as "APPROVED WITH MINOR REVISIONS" because:
- The overall approach is correct and follows existing patterns
- The critical try/finally fix is straightforward
- The test correction is minor
- No architectural changes needed
