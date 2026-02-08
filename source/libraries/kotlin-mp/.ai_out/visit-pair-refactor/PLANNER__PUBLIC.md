# Visit Pair Refactoring - Planning Summary

## Overview
This plan details how to refactor visit history reads to use a new `VisitPair` structure instead of requiring callers to manually pair raw FOCUS/UNFOCUS events.

## Key Design Decisions

### 1. Additive API
The refactoring adds new methods to `VisitEventsBundle` while preserving all existing APIs. This ensures backward compatibility for tests that verify raw FOCUS/UNFOCUS sequences.

### 2. Lazy Computation
Visit pairs are computed lazily from the underlying events:
- No overhead if caller only needs raw events
- Computed once and cached on first access
- Single-pass O(n) algorithm

### 3. Per-Note Pairing
Pairing is done per note, matching the semantic meaning that a visit pair represents one visit to one note.

## Implementation Phases

| Phase | Description | Key Files |
|-------|-------------|-----------|
| 1 | Create `VisitPair` data class | NEW: `VisitPair.kt` |
| 2 | Create pairing utility with edge case handling | NEW: `VisitPairUtil.kt` |
| 3 | Extend `VisitEventsBundle` with pair accessors | MODIFY: `VisitEventsBundle.kt` |
| 4 | Update histogram caller (optional demo) | MODIFY: `ThorgCoreGetVisitDurationDataForHistogram.kt` |

## Edge Cases Handled

| Scenario | Behavior |
|----------|----------|
| FOCUS followed by UNFOCUS | Normal pair creation |
| Trailing FOCUS (no UNFOCUS) | No pair - note currently in focus |
| Orphaned UNFOCUS (no prior FOCUS) | Log warning, skip event |
| Consecutive FOCUS events | Create pair (auto-unfocus semantics) |

## API Preview

```kotlin
// NEW VisitPair data class
data class VisitPair(
  val focusTimestampMillis: Long,
  val durationOfVisitMillis: Long,
)

// Extended VisitEventsBundle
data class VisitEventsBundle(...) {
  // Existing (unchanged):
  fun allFlat(): List<VisitHistoryEvent>
  fun forNote(noteId: NoteId): List<VisitHistoryEvent>

  // NEW:
  val pairsForNote: Map<NoteId, List<VisitPair>>
  fun allPairsFlat(): List<VisitPair>
  fun pairsForNote(noteId: NoteId): List<VisitPair>
}
```

## Effort Estimate
~2 hours total implementation time.

## Detailed Plan
See `DETAILED_PLAN.md` for complete implementation details, test strategy, and technical considerations.
