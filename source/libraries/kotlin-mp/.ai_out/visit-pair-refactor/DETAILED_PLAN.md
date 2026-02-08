# Visit Pair Refactoring - Detailed Implementation Plan

## 1. Problem Understanding

### Goal
Refactor the visit history read side to expose a `VisitPair` abstraction that encapsulates the FOCUS/UNFOCUS pairing logic, instead of requiring callers to manually pair raw `VisitHistoryEvent` objects.

### Key Requirements
1. Create `VisitPair` data class with `focusTimestampMillis` and `durationOfVisitMillis`
2. **Read-side only** - the writing/persistence layer remains unchanged (still writes FOCUS/UNFOCUS events)
3. Extend `VisitEventsBundle` to expose visit pairs
4. Maintain backward compatibility for tests that verify FOCUS/UNFOCUS sequences

### Assumptions
- A valid visit pair is a FOCUS event followed by an UNFOCUS event for the same note
- An orphaned FOCUS (no subsequent UNFOCUS) represents a note currently in focus - not a complete pair
- An orphaned UNFOCUS should be handled gracefully (logged as warning, skipped)
- Events within a note's event list are already sorted by timestamp (guaranteed by persistence layer)

---

## 2. High-Level Architecture

### Component Overview

```
                                    VisitEventsBundle
                                    +------------------+
                                    | eventsForNote    |  <-- Raw events (existing)
                                    | allFlat()        |
                                    | forNote(noteId)  |
    [Persistence Layer]  ------>    +------------------+
    (unchanged)                     | pairsForNote     |  <-- NEW: Visit pairs
                                    | allPairsFlat()   |
                                    +------------------+
                                            |
                                            v
                                    +------------------+
                                    |    VisitPair     |  <-- NEW data class
                                    +------------------+
```

### Key Design Decisions

1. **Add methods to `VisitEventsBundle`** rather than creating a separate bundle type
   - Keeps the API simple
   - Lazy computation on first access via property delegate

2. **Lazy pairing computation** - pairs are computed from events on demand, not at construction
   - Avoids work if caller only needs raw events
   - Caches result after first computation

3. **Per-note pairing** - pairing is done per note, not across all notes
   - Events are already grouped by note in `eventsForNote`
   - Matches semantic meaning (a visit pair is for one note)

---

## 3. Implementation Phases

### Phase 1: Create VisitPair Data Class

**Goal**: Define the new data structure for representing a completed visit.

**Components Affected**:
- New file: `thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/data/VisitPair.kt`

**Key Steps**:
1. Create `VisitPair` data class in the data package:
   ```kotlin
   data class VisitPair(
     /** Timestamp millis since epoch when FOCUS started */
     val focusTimestampMillis: Long,
     /** Duration of visit in millis, derived from UNFOCUS - FOCUS timestamp */
     val durationOfVisitMillis: Long,
   )
   ```
2. Add computed property for convenience:
   ```kotlin
   val unfocusTimestampMillis: Long
     get() = focusTimestampMillis + durationOfVisitMillis
   ```

**Dependencies**: None

**Verification**:
- File compiles without errors
- Unit test for computed property

---

### Phase 2: Create Pairing Utility Function

**Goal**: Implement the logic to convert a list of `VisitHistoryEvent` into `List<VisitPair>`.

**Components Affected**:
- New file: `thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/data/VisitPairUtil.kt`

**Key Steps**:
1. Create utility function (or extension function on `List<VisitHistoryEvent>`):
   ```kotlin
   fun List<VisitHistoryEvent>.toVisitPairs(
     outFactory: OutFactory  // For warning logging
   ): List<VisitPair>
   ```

2. Implement pairing algorithm:
   - Iterate through events in order
   - Track "pending focus" state
   - When FOCUS: store as pending
   - When UNFOCUS:
     - If pending focus exists: create pair, clear pending
     - If no pending focus: log warning (orphaned UNFOCUS), skip
   - At end: pending focus (if any) is not paired (note currently in focus)

3. Handle edge cases:
   - **Orphaned UNFOCUS**: Log warning, skip event
   - **Consecutive FOCUS without UNFOCUS**: This shouldn't happen due to auto-unfocus logic, but if it does, treat as auto-unfocus (create pair with second FOCUS timestamp as unfocus time)
   - **Empty list**: Return empty list

**Dependencies**: Phase 1

**Verification**:
- Unit tests covering:
  - Normal FOCUS/UNFOCUS pairs
  - Multiple pairs in sequence
  - Trailing FOCUS (no pair created)
  - Orphaned UNFOCUS (warning logged, skipped)
  - Consecutive FOCUS events
  - Empty input

---

### Phase 3: Extend VisitEventsBundle

**Goal**: Add visit pair accessors to `VisitEventsBundle`.

**Components Affected**:
- Modify: `thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/data/VisitEventsBundle.kt`

**Key Steps**:
1. Add lazy-computed property for pairs per note:
   ```kotlin
   data class VisitEventsBundle(
     val eventsForNote: Map<NoteId, List<VisitHistoryEvent>>,
     private val outFactory: OutFactory,  // NEW: needed for warning logging
   ) {
     // Existing methods...

     /** Lazily computed visit pairs per note */
     val pairsForNote: Map<NoteId, List<VisitPair>> by lazy {
       eventsForNote.mapValues { (_, events) ->
         events.toVisitPairs(outFactory)
       }
     }

     fun allPairsFlat(): List<VisitPair> = pairsForNote.values.flatten()

     fun pairsForNote(noteId: NoteId): List<VisitPair> =
       pairsForNote[noteId] ?: emptyList()
   }
   ```

2. Update constructor sites to pass `outFactory`:
   - `VisitHistoryPersistenceLayerUnsynced.getAllVisitEventsForUser()`

**Dependencies**: Phase 2

**Verification**:
- Existing tests still pass
- Unit tests for new methods

---

### Phase 4: Update Callers (Optional / Incremental)

**Goal**: Demonstrate usage of new API by refactoring one key caller.

**Components Affected**:
- Modify: `thorgSandbox/src/jvmMain/kotlin/com/thorg/core/ThorgCoreGetVisitDurationDataForHistogram.kt`

**Key Steps**:
1. Replace manual pairing logic:
   ```kotlin
   // BEFORE:
   val millisDurationList = events
     .allFlat()
     .windowed(2, 1)
     .filter { (first, second) ->
       first.action == FOCUS && second.action == UNFOCUS
     }
     .map { (first, second) ->
       second.timestampMillis - first.timestampMillis
     }
     .filter { it < millisCutOffLessThan }

   // AFTER:
   val millisDurationList = events
     .allPairsFlat()
     .map { it.durationOfVisitMillis }
     .filter { it < millisCutOffLessThan }
   ```

**Dependencies**: Phase 3

**Verification**:
- Output is identical to before

---

## 4. Technical Considerations

### Edge Case Handling Detail

| Scenario | Events Sequence | Behavior | Rationale |
|----------|-----------------|----------|-----------|
| Normal pair | F -> U | Create pair | Happy path |
| Note in focus | F (end) | No pair | Visit not complete |
| Orphaned UNFOCUS | U -> F | Skip U, log warning | Data corruption/recovery |
| Double FOCUS | F1 -> F2 | Pair(F1, F2_time) | Auto-unfocus semantics |
| Empty | (none) | Empty pairs | Trivial |

### Performance Considerations
- Lazy computation means no overhead if pairs are not accessed
- Single pass through events for pairing (O(n))
- Cached after first computation per bundle instance

### Thread Safety
- `VisitEventsBundle` is a data class with immutable collections
- Lazy computation is fine - Kotlin's `lazy` is thread-safe by default

---

## 5. Testing Strategy

### New Unit Tests Required

**File: `VisitPairUtilTest.kt`**
- `GIVEN empty event list WHEN toVisitPairs THEN returns empty list`
- `GIVEN single FOCUS event WHEN toVisitPairs THEN returns empty list (note in focus)`
- `GIVEN FOCUS then UNFOCUS WHEN toVisitPairs THEN returns single pair with correct duration`
- `GIVEN multiple FOCUS/UNFOCUS pairs WHEN toVisitPairs THEN returns all pairs in order`
- `GIVEN orphaned UNFOCUS at start WHEN toVisitPairs THEN skips it and logs warning`
- `GIVEN consecutive FOCUS events WHEN toVisitPairs THEN creates pair with second focus as unfocus`

**File: `VisitEventsBundleTest.kt` (or extend existing)**
- `pairsForNote returns correct pairs for each note`
- `allPairsFlat returns all pairs across notes`
- `pairsForNote for non-existent note returns empty list`

### Existing Tests
- All existing tests should continue to pass unchanged
- They verify raw event sequences, not pairs

---

## 6. File Changes Summary

| File | Change Type | Description |
|------|-------------|-------------|
| `thorgCore/.../data/VisitPair.kt` | NEW | VisitPair data class |
| `thorgCore/.../data/VisitPairUtil.kt` | NEW | Pairing utility function |
| `thorgCore/.../data/VisitEventsBundle.kt` | MODIFY | Add outFactory param, add pair methods |
| `thorgCore/.../persistence/VisitHistoryPersistenceLayerUnsynced.kt` | MODIFY | Pass outFactory to VisitEventsBundle |
| `thorgSandbox/.../ThorgCoreGetVisitDurationDataForHistogram.kt` | MODIFY | Use new pair API (optional, demonstrates usage) |

---

## 7. Open Questions / Decisions Needed

### Q1: OutFactory Dependency in VisitEventsBundle
**Issue**: Adding `outFactory` to `VisitEventsBundle` constructor changes its signature.

**Options**:
1. Add to constructor (preferred - follows existing patterns)
2. Pass to method calls instead of constructor
3. Use a global/default logger (not recommended - breaks DI patterns)

**Recommendation**: Option 1 - add to constructor. It's consistent with how logging is done elsewhere in the codebase.

### Q2: Handling Consecutive FOCUS Events
**Issue**: Should F1 -> F2 create a pair with duration = F2_time - F1_time?

**Recommendation**: Yes, treat as implicit auto-unfocus. This matches the existing auto-unfocus behavior in the system where focusing a new note auto-unfocuses the previous one.

### Q3: Should `VisitPair` include NoteId?
**Current Design**: No - pairs are accessed via note-keyed maps.

**Alternative**: Include `noteId` in `VisitPair` for `allPairsFlat()` use cases.

**Recommendation**: Keep as-is for now. If callers need noteId with pairs, they can use `pairsForNote` map. Can add later if needed.

---

## 8. Risks and Mitigations

| Risk | Probability | Impact | Mitigation |
|------|-------------|--------|------------|
| Breaking existing tests | Low | Medium | All existing APIs preserved, new APIs are additive |
| Performance regression | Low | Low | Lazy computation, single-pass algorithm |
| Wrong pairing logic | Medium | High | Comprehensive unit tests for edge cases |

---

## 9. Estimated Effort

| Phase | Estimated Time |
|-------|----------------|
| Phase 1: VisitPair class | 15 min |
| Phase 2: Pairing utility + tests | 45 min |
| Phase 3: VisitEventsBundle extension + tests | 30 min |
| Phase 4: Update histogram caller | 15 min |
| **Total** | ~2 hours |
