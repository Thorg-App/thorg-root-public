# Plan Reviewer - Private Notes

## Code Investigation Results

### VisitEventsBundle Current State
- Location: `thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/data/VisitEventsBundle.kt`
- Simple data class with single property `eventsForNote: Map<NoteId, List<VisitHistoryEvent>>`
- Two methods: `allFlat()` and `forNote(noteId)`
- No dependencies, clean data structure

### Construction Sites
Found ONE place constructing VisitEventsBundle:
- `VisitHistoryPersistenceLayerUnsynced.getAllVisitEventsForUser()` line 171: `return VisitEventsBundle(result)`

This is good - single construction point means any constructor change has minimal blast radius.

### Interface Chain
```
VisitHistoryPersistenceLayer (interface)
  -> VisitHistoryPersistenceLayerUnsynced (implementation)

VisitHistoryService (interface)
  -> VisitHistoryServiceImpl (delegates to persistence)
```

### Critical Bug Found in Sandbox Code

`ThorgCoreGetVisitDurationDataForHistogram.kt` lines 41-48:
```kotlin
val millisDurationList =
  events
    .allFlat()  // Flattens ALL events from ALL notes into single list
    .windowed(2, 1)  // Takes pairs of consecutive events
    .filter { (first, second) ->
      first.action == VisitAction.FOCUS && second.action == VisitAction.UNFOCUS
    }
    // ...
```

This is WRONG. If events are [NoteA:FOCUS, NoteB:UNFOCUS], it would create a pair even though they're for different notes. The new API correctly pairs only within notes.

## My Assessment of OutFactory Question

The plan asks: "Is adding `outFactory` to `VisitEventsBundle` constructor the right approach?"

**My strong opinion: NO.**

Reasons:
1. Data classes should be data-only. Adding OutFactory makes it a service-ish class.
2. The warning is for orphaned UNFOCUS - likely old data from migrations. Who reads these logs? What action can they take?
3. Constructor pollution spreads to all callers.
4. PARETO: 80% solution is to just skip anomalies silently.

If logging is truly needed, alternatives:
- Return `PairingResult(pairs, anomalies)` - let caller decide
- Extension function takes outFactory as param (not stored)
- Just... don't log it

## Consideration: Extension Functions vs Class Methods

The plan adds methods to VisitEventsBundle. Alternative: pure extension functions.

Pros of extension functions:
- Zero change to existing class
- No constructor modification
- Discoverable via IDE autocomplete
- Can live in separate file

Cons:
- No lazy caching (but is this needed? bundles are typically used once)
- Slightly less "discoverable" in class definition

I mentioned this as optional in review. Either approach works.

## Files Written
- PLAN_REVIEW.md - Full review with verdict
- PLAN_REVIEWER__PUBLIC.md - Summary for team
- PLAN_REVIEWER__PRIVATE.md - This file
