# Plan Reviewer Private Context

## Review Session Info
- Date: 2025-12-02
- Reviewer: PLAN_REVIEWER agent
- Branch: exception-serialization
- Plan: Structured exception cause chain serialization

## Key Files Analyzed

1. **Plan Document**: `.ai_out/exception-serialization-structured-causes/PLANNER__PUBLIC.md`
2. **Current Implementation**: `asgardCore/src/commonMain/kotlin/com/asgard/core/data/SerializableThrowable.kt`
3. **Current Tests**: `asgardCore/src/jvmTest/kotlin/com/asgard/core/data/SerializableThrowableTest.kt`
4. **Integration Test**: `thorgCore/src/jvmTest/kotlin/com/thorg/core/orchestration/impl/thorg_kernel_impl/ThorgKernelImplNotParserThrowsIntegTest.kt`
5. **Utility Functions**: `asgardCore/src/commonMain/kotlin/com/asgard/core/util/Exceptions.kt`

## Critical Findings

### DRY Violation (Most Serious)

The plan's `formatStackTraceFramesOnly` implementation includes exception class and message at the start:

```kotlin
append(throwable::class.qualifiedName ?: throwable::class.simpleName ?: "Unknown")
throwable.message?.let { append(": ").append(it) }
appendLine()
```

This is fundamentally wrong because:
1. SerializableThrowable already has `className` and `message` fields
2. This duplicates knowledge in the data structure
3. The KDoc says "returns a string with each stack frame on its own line" but doesn't match
4. Makes the field name `stackTrace` misleading

### Missing Cycle Detection

The recursive `cause` traversal has no protection against:
- Circular references (throwable.cause == throwable)
- Infinite chains (A -> B -> A)
- Deep nesting DoS

The plan mentions "kotlinx.serialization handles recursive structures correctly" but that's only true for SERIALIZATION, not for BUILDING the recursive structure. The cycle would occur during `fromThrowable` traversal, before serialization even starts.

### Test Compatibility Issue

The integration test checks:
```kotlin
event.error.stackTrace shouldContain "Parsing failed-1"
```

With frames-only approach, the message won't be in stackTrace. The plan acknowledges this but doesn't clearly resolve it. This needs explicit fixing.

## Positive Aspects

1. **Structural Improvement**: Nested objects are better than embedded strings
2. **Maintains Values Handling**: Correctly preserves AsgardBaseException.values at proper levels
3. **Good Test Coverage**: Comprehensive test scenarios planned
4. **Risk Awareness**: Plan identifies potential issues

## PARETO Analysis

The plan delivers significant value (structured cause chains) but at considerable complexity:
- New platform-specific functions
- Recursive serialization logic
- Test updates across codebase
- Breaking change management

Alternative consideration: Just add `causeMessage: String?` field would give 80% of value with 20% of effort. However, if full nested structure is truly needed for log analysis tools, the complexity is justified.

## Kotlin MP Concerns

1. **iOS Implementation**: Too minimal, could do better with available APIs
2. **Error Handling**: Missing defensive patterns from `getStackTraceAsString`
3. **Platform Testing**: Plan doesn't mention testing on iOS/JS targets

## Project Standards Alignment

| Standard | Compliant | Notes |
|----------|-----------|-------|
| DRY | ❌ | Stack trace duplicates class/message |
| SRP | ✅ | Clear responsibilities |
| KISS | ⚠️ | Could be simpler |
| No Hacks | ✅ | Straightforward approach |
| Be Explicit | ✅ | Clear data structures |
| Compose over Inherit | ✅ | N/A |
| Manual DI | ✅ | N/A |
| Immutability | ✅ | Data class with val |

## Recommendations Priority

**Must Fix (Blocking):**
1. Remove class/message from stack trace formatting
2. Add cycle detection with depth limit
3. Fix integration test strategy

**Should Fix (Important):**
4. Improve iOS implementation
5. Add defensive error handling
6. Better naming alignment

**Nice to Have:**
7. More edge case tests
8. Explicit null serialization control
9. Better KDoc

## Questions Remaining

1. What tools/systems parse the JSON? How will they adapt?
2. Is full nested structure needed, or would cause message suffice?
3. Has iOS testing been considered?

## Review Decision Rationale

Chose "NEEDS REVISION" because:
- Critical DRY violation is a fundamental design flaw
- Missing cycle detection could cause crashes
- Test compatibility unclear

Not "REJECTED" because:
- Core idea is sound
- Fixes are straightforward
- With changes, this becomes a solid plan

## Next Steps for Planner

1. Fix `formatStackTraceFramesOnly` to return ONLY frames
2. Add cycle detection logic
3. Update test plan to check `message` field
4. Consider whether full nesting is needed vs simpler alternative
5. Address iOS and error handling concerns

## Files That Need Review After Revision

- Updated plan document
- Revised `formatStackTraceFramesOnly` implementation
- Cycle detection logic
- Updated test strategy

## Time Investment

This review took approximately 30 minutes of careful analysis across:
- Plan document reading
- Code inspection
- Test strategy evaluation
- Alternative consideration
- Project standards checking
