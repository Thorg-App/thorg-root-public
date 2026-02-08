# Plan Review

## Executive Summary

The plan is well-structured and follows PARETO principles - it adds a simple boolean flag to control existing behavior rather than deleting code. The implementation approach is correct. One clarification needed around integration test configuration override mechanism, and one simplification opportunity for documentation.

## Critical Issues (BLOCKERS)

None.

## Major Concerns

### 1. Integration Test Configuration Override Mechanism Not Specified

- **Concern:** Phase 5 identifies two options (A: `application-test.yml`, B: programmatic config) but does not specify which to use or HOW to implement it.
- **Why:** The existing `MicronautAsgardDescribeSpec` calls `ApplicationContext.run()` with no parameters. For Option B to work, either:
  - (a) Modify `MicronautAsgardDescribeSpec` to accept config overrides via constructor parameter, OR
  - (b) Create a test-specific context in the specific test (breaks shared infrastructure pattern)
- **Suggestion:** Recommend Option A (`application-test.yml` with `send-markdown-changes-to-native-editor: true`) as simpler. Alternatively, specify exactly how to modify `MicronautAsgardDescribeSpec` to support config overrides if Option B is preferred.

**Current code in `MicronautAsgardDescribeSpec.kt`:**
```kotlin
// Line 88
applicationContextImpl = ApplicationContext.run()  // No properties passed
```

**For Option B, this would need to become:**
```kotlin
applicationContextImpl = ApplicationContext.run(configOverrides)
```

## Simplification Opportunities (PARETO)

### 1. Design Note May Be Unnecessary

- **Current approach:** Phase 6 creates a design note at `/dendron_notes/thorg-vault/t.int.vsc.design.sse.send-markdown-to-native-config.md`
- **Simpler alternative:** Rely on anchor points + code comments (already planned). The anchor point `anchor_point.sse_config_send_to_native` links to the code, and the KDoc explains the rationale.
- **Value:** Eliminates one file to maintain. Design notes are valuable for complex decisions, but this is a simple "VSCode already handles this via file-watching" decision that fits in a comment.

## Minor Suggestions

### 1. Property Naming Decision (Agree with Plan)

The plan asks about `send-markdown-changes-to-native-editor` vs `send-to-native-editor`. Agree with the plan's recommendation: **longer name is more explicit and self-documenting**. The extra characters cost nothing at runtime.

### 2. Consider Adding Logging

When the flag is false and `targetStreamsFor()` returns `emptySet()`, consider adding a trace/debug log line. This aids debugging if someone wonders why SSE events are not appearing. Example:
```kotlin
MarkdownChangeOrigin.WebviewEditor -> {
    if (sseConfig.sendMarkdownChangesToNativeEditor) {
        setOf(SseStreamId.ThorgExtHost)
    } else {
        // Consider: out.trace("Skipping SSE to native editor (disabled by config)")
        emptySet()
    }
}
```

## Strengths

1. **Preserves existing infrastructure:** Does not delete code, just gates it. Future reversibility is maintained.

2. **Follows PARETO:** Single boolean flag with minimal code changes achieves the goal.

3. **Correct default:** Flag defaults to OFF (no SSE to native), which is the desired production behavior.

4. **Explicit anchor points:** Properly links configuration to code for future discoverability.

5. **Clean test structure:** Unit test plan with separate describe blocks for each configuration state follows project conventions.

6. **Thread safety acknowledged:** Correctly notes no concerns since config is immutable after startup.

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Required revision:** Clarify Phase 5 integration test configuration approach - either specify use of `application-test.yml` (simpler) or provide concrete code for how `MicronautAsgardDescribeSpec` should be modified to support config overrides.

**Optional simplification:** Consider dropping Phase 6 (design note) and relying on anchor points + code comments.
