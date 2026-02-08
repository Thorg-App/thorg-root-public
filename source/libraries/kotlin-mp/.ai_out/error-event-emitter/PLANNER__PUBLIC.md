# Error Event Emitter - Implementation Plan Summary

## Overview
Emit an `ErrorLoggedEvent` whenever `LogLevel.ERROR` (40) or `LogLevel.FATAL` (50) is logged, enabling consumers to react to errors (e.g., for notifications).

## Key Decisions

### 1. Event Class Location
- `ErrorLoggedEvent` goes in `thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/events/data/`
- Follows existing event patterns (serializable, extends Event)

### 2. OutConsumer Location
- `ErrorLogEventOutConsumer` goes in `thorgCore/src/commonMain/kotlin/com/thorg/core/out/`
- Direct implementation without separate interface (YAGNI - only one implementation)

### 3. Hook-up Mechanism
- Consumer created in ServerOutFactory (stored in instance field)
- ServerOutFactory provides `getErrorLogEventOutConsumer()` getter
- EventSystem hooks consumer after creation in PreMicronautFactory
- Consumer caches events until hooked, then flushes and sends directly

### 4. Error Level Filtering
- Only ERROR (40) and FATAL (50) trigger events
- DATA_ERROR (25) is explicitly excluded
- Filtering done in OutConsumer, not in OutGeneral

## Architecture

```
+---------------------------------------------------------------+
|                    PreMicronautFactory                        |
|                                                               |
|  1. ServerOutFactory creates ErrorLogEventOutConsumer         |
|  2. OutFactory created with consumer                          |
|  3. EventSystem created                                       |
|  4. serverOutFactory.getErrorLogEventOutConsumer()            |
|        ?.hookEventSystem(eventSystem)                         |
+---------------------------------------------------------------+

+---------------------------------------------------------------+
|                  ErrorLogEventOutConsumer                     |
|                                                               |
|  State: Unhooked                                              |
|  +-- consume(outDataLine) -> cache to MutableSynchronizedList |
|  +-- hookEventSystem() -> transition to Hooked, flush cache   |
|                                                               |
|  State: Hooked                                                |
|  +-- consume(outDataLine) -> emit to EventSystem directly     |
+---------------------------------------------------------------+
```

## Files to Create/Modify

### New Files
1. `thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/events/data/ErrorLoggedEvent.kt`
2. `thorgCore/src/commonMain/kotlin/com/thorg/core/out/ErrorLogEventOutConsumer.kt`
3. `thorgCore/src/jvmTest/kotlin/com/thorg/core/out/ErrorLogEventOutConsumerTest.kt`

### Modified Files
1. `thorgCore/src/commonMain/kotlin/com/thorg/core/orchestration/events/EventType.kt` - Add ErrorLogged entry
2. `thorgServer/.../ServerOutFactory.kt` - Store consumer in instance field, add getter
3. `thorgServer/.../PreMicronautFactory.kt` - Hook consumer to EventSystem

## Event Data

```kotlin
@Serializable
class ErrorLoggedEvent(
    val logLevel: LogLevel,
    val message: String,
    val sourceClass: String,
    val timestampMillis: Long,  // epochMillis for cross-platform serialization
) : Event(EventType.ErrorLogged)
```

## Thread Safety
- Uses `MutableSynchronizedList` for thread-safe caching
- State transition protected by mutex
- No race conditions possible with the design
- `droppedEventCount` tracked with AtomicInt

---

# PLANNER Iteration Response - Addressing Reviewer Feedback

## Feedback Response Summary

### MUST FIX #1: SRP Violation in ServerOutFactory - ACCEPTED

**Change:** Store consumer in instance field and provide separate getter. Keep original `getOutConsumers()` return type.

```kotlin
class ServerOutFactory(...) {
  private var errorLogEventOutConsumer: ErrorLogEventOutConsumer? = null
  fun getErrorLogEventOutConsumer(): ErrorLogEventOutConsumer? = errorLogEventOutConsumer

  private fun getOutConsumers(...): MutableList<OutConsumer> {
    // ... existing code ...
    val consumer = ErrorLogEventOutConsumer()
    errorLogEventOutConsumer = consumer
    outConsumers.add(consumer)
    return outConsumers  // Original return type preserved
  }
}
```

### MUST FIX #2: Silent Event Dropping - ACCEPTED

**Change:** Add AtomicInt counter for dropped events. Document as acceptable trade-off in KDoc.

**Rationale:**
- 100+ errors before initialization indicates catastrophic startup failure
- Logging dropped events could cause recursion
- Primary use case (UI notifications) doesn't require historical completeness

### RECOMMENDATION #3: Timestamp Type - REJECTED

**Rationale:** Keep `Long` (matches existing pattern in `VisitHistoryEvent`). Field renamed to `timestampMillis` for clarity.

### RECOMMENDATION #4: HookableToEventSystem Interface - ACCEPTED (Removed)

**Change:** Remove interface, implement `hookEventSystem` directly on `ErrorLogEventOutConsumer`.

**Benefits:** One less file, simpler design (KISS), can extract interface later if needed (YAGNI).

## Summary of Changes from Original Plan

| Item | Status | Change |
|------|--------|--------|
| SRP in getOutConsumers | FIXED | Use instance field + getter |
| Silent event dropping | FIXED | Add counter, document trade-off |
| Timestamp type | KEPT | Long, renamed to timestampMillis |
| HookableToEventSystem | REMOVED | Direct implementation |

## Ready for Implementation: YES
