# Public Context: Plan Review for refactor-test-out-manager

## Review Status: NEEDS REVISION

## Key Findings

### Blocking Issue: Unnecessary Intermediate Layer
The plan preserves `TestOutManagerStaticWrapImpl` creating 3 layers of indirection when 2 would suffice:
- Current: `TestOutManagerStaticWrapImpl` -> `TestOutManagerStatic`
- Proposed: `TestOutManagerStaticWrapImpl` -> `TestOutManagerStatic` -> `TestOutManagerImpl`
- Recommended: `TestOutManager.standard()` -> `TestOutManagerImpl` (with `TestOutManagerStatic` holding instance for backward compat)

### Recommended Simplified Architecture
```
TestOutManager (interface)
    ^
    |
TestOutManagerImpl (implements interface, contains all logic)
    ^
    |
TestOutManagerStatic.instance (holds single instance, static methods delegate to it)
```

### Auto-Fail Test Consideration
The proposed test for auto-fail-on-error is redundant - `AsgardDescribeSpecInActionIntegTest` already tests this behavior via `afterTestLogLevelVerifyConfig = VerifyNoLinesAtOrAbove(LogLevel.WARN)`.

## Required Changes for Approval

1. Remove or deprecate `TestOutManagerStaticWrapImpl` as part of this refactor
2. Have `TestOutManager.standard()` return `TestOutManagerImpl` directly
3. Either remove auto-fail test from scope or justify why explicit coverage is needed

## Files That Will Change (Revised)

| File | Change |
|------|--------|
| `TestOutManagerImpl.kt` | NEW - implements `TestOutManager` interface |
| `TestOutManagerStatic.kt` | MODIFY - hold instance, delegate static methods |
| `TestOutManagerStaticWrapImpl.kt` | REMOVE or DEPRECATE |
| `TestOutManager.kt` | MODIFY - `standard()` returns `TestOutManagerImpl` |

## What Was Good

- Clear goal aligning with DI principles
- Backward compatibility emphasis
- Correct step sequencing
- Good use of architecture diagrams
