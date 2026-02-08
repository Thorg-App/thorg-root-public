# Plan Reviewer Private Notes

## Review Context

Reviewed the DETAILED_PLAN.md for visit history compact format implementation.

## Codebase Validation Performed

### Files Examined
- `VisitPair.kt` - Confirmed structure with `focusTimestampMillis`, `durationOfVisitMillis`, derived `unfocusTimestampMillis`
- `ClosedFocusWindow` in `Windows.kt` - Has `focusTimestamp`, `sessionDurationMillis`, `noteId` - straightforward conversion
- `VisitHistoryFile.kt` - Current `appendEvent()`, `readLastEventDuringInitWithSelfHealing()` implementations
- `VisitWriteChannel.kt` - `AwaitableChannelImpl<ResolvedPendingVisitEvent>`, interface `EnqueuerToVisitWriteChannel`
- `SingleIterationProcessor.kt` - `performPass2WritePairs()` writes two separate events
- `VisitHistoryPersistenceLayer.kt` - `persistEvent()`, `getAllVisitEventsForUser()`
- `VisitHistoryFileLocator.kt` - Directory at `.resolveDirectory("v")` line 51
- `LastVisitEventsCache.kt` - Stores `Map<NoteId, VisitHistoryEvent>`
- `VisitEventsBundle.kt` - `Map<NoteId, List<VisitHistoryEvent>>`
- `VisitPairUtil.kt` - `toVisitPairs()` extension function
- `VisitHistoryFile_SelfHealingTest.kt` - Tests for SIGKILL recovery

### Callers of getAllVisitEventsForUser
Found 14+ test files plus production code. Key ones:
- `VisitHistoryServiceExtensions.kt` (test utility)
- Multiple integ tests in `visitHistoryService/` directory
- `ThorgCoreGetVisitDurationDataForHistogram.kt` (sandbox)

## Key Technical Observations

1. **Channel type must include NoteId**: Plan correctly identifies this but framing is confusing with "Option A/Option B"

2. **Self-healing removal is safe**: New format writes complete pairs atomically, so dangling FOCUS impossible

3. **API change has wide impact**: The `getAllVisitEventsForUser()` return type change affects many callers

4. **Cache semantics change subtly**: Validation moves from "event after event" to "pair after pair" using unfocus timestamp

## Items Not Blocking

- Test file naming conventions - plan follows existing patterns
- Documentation updates - plan correctly identifies this as out of scope
- Migration - explicitly out of scope per requirements

## My Verdict Rationale

Chose "APPROVED WITH MINOR REVISIONS" because:
- Plan is fundamentally sound and well-structured
- No architectural flaws
- Issues are clarification/completeness, not design problems
- Implementation can proceed once API compatibility question is resolved

## If Re-reviewing

Would want to see:
1. Explicit decision on `getAllVisitEventsForUser()` API change vs new method
2. Complete list of affected callers
3. Clearer Step 4.1 without confusing options
