# Plan Reviewer Private Notes

## Review Context
- Date: 2025-12-04
- Reviewer: Expert Plan Reviewer (PARETO-focused, Anti-over-engineering)
- Task: Review error event emitter implementation plan

## Initial Observations

### Architecture Pattern Match
✅ The plan follows existing patterns:
- Event class structure matches LookupReadyEvent, SearchReadyEvent patterns
- OutConsumer implementation matches OutLinesAccumulator pattern
- Module placement is appropriate (thorgCore for events, thorgServer for wiring)

### Key Design Decisions to Evaluate

#### 1. HookableToEventSystem Interface
**Concern**: Is this abstraction necessary?
- USAGE: Only one implementation (ErrorLogEventOutConsumer)
- COMPLEXITY: Adds interface, state machine, caching logic
- ALTERNATIVE: Could we make EventSystem available earlier? Or accept lost events?

**Assessment**:
- The initialization order problem is REAL (OutFactory before EventSystem)
- Interface provides testability (can mock hook state)
- BUT: Interface may be premature - could inline into consumer initially
- DECISION: Borderline - not blocking but worth questioning

#### 2. State Machine Pattern
The plan uses sealed interface HookState with Unhooked/Hooked states.

**Analysis**:
- Thread-safe state transitions via mutex
- Prevents double-hook
- BUT: Adds complexity for what is essentially a nullable EventEmitter

**Simpler Alternative**:
```kotlin
private val mutex = Mutex()
private var eventEmitter: EventEmitter? = null
private val cachedEvents = MutableSynchronizedList<ErrorLoggedEvent>()
```

**Assessment**: The sealed interface is more explicit but not significantly simpler than nullable. Acceptable.

#### 3. Cache Limit (MAX_CACHED_EVENTS = 100)
**Good**: Prevents unbounded memory growth
**Question**: What happens to event 101? Silently dropped?
**Assessment**: Need to verify this is acceptable behavior or add logging

#### 4. Error Level Filtering
Plan filters at OutConsumer level (not in OutGeneral).

**Assessment**:
✅ CORRECT placement - follows SRP
✅ Only ERROR/FATAL, excludes DATA_ERROR explicitly
✅ Uses Set for O(1) lookup

#### 5. Event Data Structure
```kotlin
ErrorLoggedEvent(
    logLevel: LogLevel,
    message: String,
    sourceClass: String,
    timestamp: Long,  // epochMillis
)
```

**Concern**: Why timestamp: Long instead of Instant?
- OutDataLine has timestamp: Instant
- Plan converts to epochMillis for "cross-platform serialization"

**Analysis**: Need to verify if kotlinx.datetime.Instant is serializable in KMP.
If it is, prefer Instant over Long for type safety.

#### 6. Thread Safety
**Analysis**:
- MutableSynchronizedList for caching: ✅
- Mutex for state transitions: ✅
- BUT: consume() reads hookState inside withLock, then emits outside
  - RACE CONDITION? Let me trace:
    - Read state inside mutex: ✅ Safe
    - State.Hooked captures EventEmitter: ✅ Immutable after capture
    - Emit outside mutex: ✅ Safe (EventEmitter is thread-safe)
- Assessment: ✅ Thread-safe

### Module Placement Review

**thorgCore** (new files):
- ErrorLoggedEvent.kt ✅ (data event)
- HookableToEventSystem.kt ✅ (core interface)
- ErrorLogEventOutConsumer.kt ✅ (core consumer)

**thorgServer** (modifications):
- ServerOutFactory.kt ✅ (creates infrastructure)
- PreMicronautFactory.kt ✅ (wires components)

**Assessment**: ✅ Correct placement

## Critical Issues Found

### 1. Silent Event Dropping at Cache Limit
```kotlin
if (cachedEvents.size() < MAX_CACHED_EVENTS) {
    cachedEvents.add(event)
}
```

**Problem**: Silently drops events beyond limit
**Impact**: Error notifications could be lost
**Recommendation**: At minimum, log when dropping (but careful not to create infinite loop!)

### 2. Timestamp Type: Long vs Instant
**Problem**: Using Long instead of Instant loses type safety
**Recommendation**: Use Instant if kotlinx.datetime supports it in serialization

### 3. Missing: What ValType for timestamp?
Plan doesn't specify ValType if consumer needs to log anything.
Based on val_type_in_out_logging_are_value_specific.md, need specific ValType.

### 4. ServerOutFactory Return Type Change
Plan says:
```kotlin
private fun getOutConsumers(...): Pair<MutableList<OutConsumer>, ErrorLogEventOutConsumer>
```

**Problem**: This changes return type AND makes function do TWO things:
1. Return list of consumers
2. Return specific consumer

**SRP Violation**: Function now has two reasons to change
**Recommendation**: Keep return type same, store consumer in instance field

### 5. ignoreIfClosing Parameter
Plan uses:
```kotlin
eventEmitter.enqueueEventForEmission(event, ignoreIfClosing = true)
```

**Question**: Is this correct? Should error events be ignored during shutdown?
**Assessment**: Probably correct - during shutdown we don't want errors to block
**Recommendation**: Add comment explaining WHY ignoreIfClosing=true

## PARETO Analysis

### What's the 80% solution?

**CURRENT PLAN**:
- Event class
- OutConsumer with state machine
- HookableToEventSystem interface
- Cache with limit
- Testing

**SIMPLER (but sufficient?)**:
- Event class (required)
- OutConsumer with nullable EventEmitter (simpler than state machine)
- NO interface (inline into consumer)
- Cache with limit (keep for safety)
- Basic testing

**COMPLEXITY COMPARISON**:
- Current: 4 new files, interface abstraction, state machine
- Simpler: 3 new files, nullable field, simpler logic

**ROI Assessment**:
- Interface: Low value (single implementation, premature abstraction)
- State machine: Medium value (clearer than nullable but not by much)
- Overall: Plan is ~15% more complex than minimal solution

**DECISION**: Not blocking, but suggest removing HookableToEventSystem interface initially

## Testing Strategy Review

Plan includes:
1. Events cached when unhooked ✅
2. Cached events flushed on hook ✅
3. Events emitted directly after hook ✅
4. Only ERROR/FATAL trigger events ✅
5. DATA_ERROR, WARN, INFO don't trigger ✅
6. Max cache limit respected ✅
7. Double-hook handled ✅

**Assessment**: ✅ Comprehensive test coverage

**Missing**:
- What happens at event 101? (beyond cache limit)
- Thread safety test (concurrent consume + hook)?
- Integration test with real EventSystem?

## Alignment with Kotlin MP Standards

✅ Code in commonMain (correct)
✅ Test in jvmTest (correct for non-JS target)
✅ Uses Kotlin MP constructs (Mutex, not synchronized)
✅ Uses structured logging (not println)
✅ Proper @ThreadSafe annotation

## Alignment with Project Principles

### DRY
✅ No obvious duplication

### SRP
⚠️ getOutConsumers() violation (returns both list AND specific consumer)

### KISS
⚠️ Could be simpler (interface may be unnecessary)

### NO-HACKS
✅ Clean, no hacks

### Be Explicit
⚠️ State machine is more explicit, but nullable might be clearer

### Favor Compile-Time Checking
✅ Uses sealed interface for states
✅ Uses Set for log levels

## Questions for Planner

1. Why Long for timestamp instead of Instant?
2. What happens to error event #101 (beyond cache)? Should we log?
3. Is HookableToEventSystem interface necessary for single implementation?
4. Why change getOutConsumers return type instead of storing in field?
5. Is ignoreIfClosing=true correct for error events during shutdown?

## Verdict Leaning

**Initial assessment**: APPROVED WITH MINOR REVISIONS

The plan is solid but has a few issues to fix:
- SRP violation in getOutConsumers
- Silent event dropping
- Possibly over-engineered with interface

Not blocking, but needs cleanup.
