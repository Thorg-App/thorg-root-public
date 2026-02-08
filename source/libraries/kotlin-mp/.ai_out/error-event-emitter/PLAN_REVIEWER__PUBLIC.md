# Plan Review: Error Event Emitter

**APPROVAL_STATUS**: ✅ **APPROVED WITH MINOR REVISIONS**

## Executive Summary

The plan is technically sound and follows existing patterns well. The architecture correctly handles the initialization order challenge, and the thread-safety approach is solid. However, there are a few issues that must be addressed:

1. **SRP Violation** in `getOutConsumers()` return type change
2. **Silent event dropping** beyond cache limit needs visibility
3. **Potential over-engineering** with single-use interface (not blocking, but worth reconsidering)

The plan delivers good value with reasonable complexity. With the minor fixes below, this is ready for implementation.

---

## Strengths

### 1. Correct Architecture Patterns ✅
- Event class follows existing patterns (`LookupReadyEvent`, `SearchReadyEvent`)
- OutConsumer implementation matches `OutLinesAccumulator` pattern
- Module placement is appropriate (thorgCore for events, thorgServer for wiring)
- Proper separation of concerns (event in thorgCore, wiring in thorgServer)

### 2. Solid Concurrency Design ✅
- `MutableSynchronizedList` for thread-safe caching
- Mutex protects state transitions
- No race conditions in the consume/hook flow
- Proper use of Kotlin MP concurrency primitives (not Java synchronized)

### 3. Smart Initialization Handling ✅
- Correctly identifies the chicken-and-egg problem (OutFactory → EventSystem)
- Cache-and-flush pattern is a clean solution
- Max cache limit prevents unbounded memory growth

### 4. Correct Filtering Logic ✅
- Only ERROR (40) and FATAL (50) levels trigger events
- DATA_ERROR (25) explicitly excluded (correct - it's user data issues, not app errors)
- Filtering at OutConsumer level (correct SRP placement)
- Uses Set for O(1) lookup efficiency

### 5. Comprehensive Testing Plan ✅
- Covers all critical scenarios (cache, flush, filter, double-hook)
- Tests negative cases (DATA_ERROR, WARN, INFO don't trigger)
- Tests edge cases (cache limit, double-hook)

### 6. Alignment with Standards ✅
- Uses commonMain (correct for shared logic)
- Tests in jvmTest (correct for non-JS target)
- Proper `@ThreadSafe` annotation
- Follows Kotlin MP standards from CLAUDE.md

---

## Critical Issues (BLOCKERS)

### 1. SRP Violation in ServerOutFactory ⚠️

**Issue**: Plan changes `getOutConsumers()` return type to `Pair<MutableList<OutConsumer>, ErrorLogEventOutConsumer>`

**Why this is bad**:
- Function now does TWO things: return list AND return specific consumer
- Violates Single Responsibility Principle
- Makes function signature complex

**Current plan**:
```kotlin
private fun getOutConsumers(
    fileFactory: SetupLevelFilePathsFactory
): Pair<MutableList<OutConsumer>, ErrorLogEventOutConsumer> {
    // ...
    val errorLogEventOutConsumer = ErrorLogEventOutConsumer()
    outConsumers.add(errorLogEventOutConsumer)
    return Pair(outConsumers, errorLogEventOutConsumer)
}
```

**Recommended fix**:
```kotlin
// Store as instance field
private var errorLogEventOutConsumer: ErrorLogEventOutConsumer? = null

private fun getOutConsumers(
    fileFactory: SetupLevelFilePathsFactory
): MutableList<OutConsumer> {
    // ... existing code ...

    val consumer = ErrorLogEventOutConsumer()
    errorLogEventOutConsumer = consumer  // Store in field
    outConsumers.add(consumer)

    return outConsumers  // Keep original return type
}

fun getErrorLogEventOutConsumer(): ErrorLogEventOutConsumer? = errorLogEventOutConsumer
```

**Impact**: Must fix before implementation - this is a clean code principle violation

---

### 2. Silent Event Dropping Beyond Cache Limit 🔇

**Issue**: Events beyond `MAX_CACHED_EVENTS=100` are silently dropped

**Current plan**:
```kotlin
if (cachedEvents.size() < MAX_CACHED_EVENTS) {
    cachedEvents.add(event)
}
// If size >= 100, event is silently lost!
```

**Why this is a problem**:
- Error notifications could be lost without any visibility
- Silent failures are bad for debugging
- Violates "Be Explicit" principle

**Recommended fix**:
```kotlin
if (cachedEvents.size() < MAX_CACHED_EVENTS) {
    cachedEvents.add(event)
} else {
    // Note: We can't use Out.error here as that would create an infinite loop
    // (error log → event → cache full → error log → ...)
    // Instead, just increment a counter or use a flag for one-time warning
    if (!droppedEventWarningLogged) {
        // Log at WARN level (won't trigger another ErrorLoggedEvent)
        // or track in a counter for monitoring
        droppedEventWarningLogged = true
    }
}
```

**Alternative**: If losing events is unacceptable, consider:
- Increasing limit to 1000
- Making limit configurable
- Using a circular buffer (overwrites oldest)

**Impact**: Must address - decide if silent dropping is acceptable or needs visibility

---

## Major Concerns (STRONG recommendations)

### 3. Timestamp: Long vs Instant 📅

**Issue**: Event uses `timestamp: Long` (epochMillis) instead of `Instant`

**Plan justification**: "epochMillis for cross-platform serialization"

**Question**: Can `kotlinx.datetime.Instant` be serialized in KMP?

If Instant is serializable (which it likely is with kotlinx.serialization), prefer it:

```kotlin
@Serializable
class ErrorLoggedEvent(
    val logLevel: LogLevel,
    val message: String,
    val sourceClass: String,
    val timestamp: Instant,  // Type-safe, no manual conversion
) : Event(EventType.ErrorLogged)
```

**Benefits**:
- Type safety (can't confuse seconds/millis/nanos)
- No manual conversion from `outDataLine.timestamp`
- More explicit (principle: "Be Explicit")

**Recommendation**: Verify if Instant is serializable, and if yes, use it instead of Long

**Impact**: Not blocking, but worth investigating for better type safety

---

## Simplification Opportunities (PARETO)

### 4. HookableToEventSystem Interface - Is It Necessary? 🤔

**Current approach**:
- New interface `HookableToEventSystem`
- Single implementation `ErrorLogEventOutConsumer`
- Abstracts the hook concept

**PARETO Analysis**:
- **Complexity added**: Interface file, abstraction, generic naming
- **Value delivered**: Testability, future extensibility
- **Current usage**: 1 implementation only

**Simpler alternative** (80% solution):
```kotlin
// NO interface - just implement directly in ErrorLogEventOutConsumer
// Still hook it in PreMicronautFactory:
val errorConsumer = serverOutFactory.getErrorLogEventOutConsumer()
errorConsumer?.hookEventSystem(eventSystem)
```

**When would interface be valuable?**
- When there's a SECOND implementation
- When you need polymorphism
- When you need to abstract the concept

**Current state**: Interface is premature abstraction

**Recommendation**:
- **OPTION A** (Preferred): Skip interface initially, add later if needed (YAGNI principle)
- **OPTION B** (Acceptable): Keep interface if you believe it aids clarity

**Impact**: Not blocking - this is a judgment call. Current plan is ~15% more complex than minimal solution, but still reasonable.

---

### 5. State Machine: Sealed Interface vs Nullable 🎭

**Current approach**:
```kotlin
private sealed interface HookState {
    data object Unhooked : HookState
    data class Hooked(val eventEmitter: EventEmitter) : HookState
}
```

**Simpler approach**:
```kotlin
private var eventEmitter: EventEmitter? = null
```

**Comparison**:
- **Sealed interface**: More explicit, compiler helps with when expressions
- **Nullable**: Simpler, more direct, everyone understands null checks

**Assessment**: Both are acceptable. Sealed interface is marginally more explicit but not significantly better.

**Recommendation**: Keep sealed interface - it's clear and not over-complex

**Impact**: No change needed - this is fine as-is

---

## Minor Suggestions (Optional improvements)

### 6. Add Comment for ignoreIfClosing=true 💬

**Current plan**:
```kotlin
state.eventEmitter.enqueueEventForEmission(event, ignoreIfClosing = true)
```

**Suggestion**: Add comment explaining WHY

```kotlin
// ignoreIfClosing=true: During shutdown, don't block on error events
// as the EventSystem may already be closing
state.eventEmitter.enqueueEventForEmission(event, ignoreIfClosing = true)
```

**Impact**: Optional - helps future maintainers understand the choice

---

### 7. Consider Thread-Safety Integration Test 🧵

**Current test plan**: Covers functional scenarios well

**Additional test to consider**:
```kotlin
"concurrent consume and hook doesn't cause race conditions" {
    // Launch multiple coroutines calling consume()
    // While another calls hookEventSystem()
    // Verify no events lost, no exceptions
}
```

**Impact**: Optional - would increase confidence in concurrency correctness

---

### 8. Add Test for Event #101 (Beyond Cache) 💯

**Current test plan**: "Max cache limit respected"

**Clarify test**:
```kotlin
"events beyond cache limit are [dropped/logged/handled]" {
    // Emit 101 ERROR events before hook
    // Verify: first 100 cached, 101st behavior is correct
}
```

**Impact**: Optional - but good to be explicit about edge case behavior

---

## Questions for PLANNER

1. **Timestamp type**: Why `Long` instead of `Instant`? Is `kotlinx.datetime.Instant` not serializable in KMP?

2. **Cache overflow**: What should happen to error event #101? Is silent dropping acceptable, or do we need visibility (counter/warning)?

3. **Interface necessity**: Is `HookableToEventSystem` needed for a single implementation? Could we add it later if a second use case emerges?

4. **SRP in getOutConsumers**: Can you refactor to avoid Pair return type (use instance field instead)?

5. **ignoreIfClosing**: Confirm this is correct for error events during shutdown (I believe it is, but worth double-checking)

---

## Alignment Assessment

| Principle | Status | Notes |
|-----------|--------|-------|
| **DRY** | ✅ Pass | No duplication detected |
| **SRP** | ⚠️ Issue | `getOutConsumers()` return type violates SRP |
| **KISS** | ⚠️ Could be simpler | Interface may be unnecessary, but not blocking |
| **NO-HACKS** | ✅ Pass | Clean solution, no shortcuts |
| **Be Explicit** | ⚠️ Minor | Silent event dropping is implicit |
| **Compile-Time Checking** | ✅ Pass | Sealed interface, Set usage |
| **Thread Safety** | ✅ Pass | Proper mutex usage |
| **KMP Standards** | ✅ Pass | Correct module placement, primitives |

---

## Final Verdict

**✅ APPROVED WITH MINOR REVISIONS**

### Must Fix Before Implementation:
1. **SRP**: Refactor `getOutConsumers()` to return original type, store consumer in field
2. **Visibility**: Address silent event dropping (add logging/counter OR increase limit OR document as acceptable)

### Strongly Recommended:
3. **Type Safety**: Investigate using `Instant` instead of `Long` for timestamp
4. **Simplification**: Consider removing `HookableToEventSystem` interface (or justify its need)

### Optional Enhancements:
5. Add comment for `ignoreIfClosing=true` rationale
6. Add thread-safety integration test
7. Add explicit test for cache overflow behavior

---

## Implementation Readiness

With the two "Must Fix" items addressed, this plan is **ready for implementation**. The architecture is sound, the patterns are correct, and the testing plan is comprehensive. The concerns raised are about clean code principles and maintainability, not about fundamental correctness.

**Estimated effort**: 4-6 hours implementation + 2-3 hours testing

**Risk level**: LOW (well-understood problem, clear solution, good testing)

**Dependencies**: None blocking (EventSystem, OutConsumer already exist)

---

**Reviewer**: Expert Plan Reviewer (PARETO-focused)
**Date**: 2025-12-04
**Review Duration**: Comprehensive analysis of architecture, patterns, and principles
