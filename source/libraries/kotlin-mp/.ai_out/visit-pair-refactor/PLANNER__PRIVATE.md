# Planner Private Notes - Visit Pair Refactoring

## Codebase Investigation Summary

### Files Examined
1. `VisitHistoryEvent.kt` - data class with action (FOCUS/UNFOCUS) and timestampMillis
2. `VisitEventsBundle.kt` - container with eventsForNote map and helper methods
3. `VisitAction.kt` - enum with FOCUS and UNFOCUS
4. `ThorgCoreGetVisitDurationDataForHistogram.kt` - key consumer that manually pairs events
5. `VisitHistoryServiceExtensions.kt` - test helper extension
6. Multiple integration tests - verify FOCUS/UNFOCUS sequences

### Key Insight
The histogram code in `ThorgCoreGetVisitDurationDataForHistogram.kt` does exactly the pairing we want to encapsulate:
```kotlin
events.allFlat()
  .windowed(2, 1)
  .filter { (first, second) -> first.action == FOCUS && second.action == UNFOCUS }
  .map { (first, second) -> second.timestampMillis - first.timestampMillis }
```

However, `windowed(2, 1)` across ALL notes has a subtle bug - it could pair events from different notes if they're adjacent in the flattened list. The per-note pairing design fixes this.

### Constructor Change Consideration
`VisitEventsBundle` needs `outFactory` for logging warnings about orphaned events. This is a constructor change that affects:
- `VisitHistoryPersistenceLayerUnsynced.getAllVisitEventsForUser()` - creates the bundle

This is a manageable change - single call site.

### Test Impact Assessment
Existing tests use `eventsForNote` and `allFlat()` to verify raw event sequences. These APIs remain unchanged, so tests should pass without modification.

### Alternative Considered: Separate Return Type
Could have created `VisitPairsBundle` as a separate type, but this would:
- Require a new service method
- Duplicate the per-note grouping structure
- Add complexity for minimal benefit

Adding methods to existing `VisitEventsBundle` is simpler and follows PARETO principle.

### Potential Future Enhancement
If `allPairsFlat()` is heavily used and callers need noteId, consider:
```kotlin
data class VisitPairWithNote(
  val noteId: NoteId,
  val pair: VisitPair,
)
```
But for now, YAGNI - keep it simple.
