# Implementation Plan: Remove PendingQueryManager

## Executive Summary

Remove PendingQueryManager and simplify SearchRequestProcessor to call SearchIndex directly. Analysis shows the queueing mechanism was never used in production - it's dead code.

## Key Insight

**PendingQueryManager's queueing logic is dead code in production.**

Why? Initialization order guarantees SearchIndex is always ready before SearchRequestProcessor is created:
1. Initializer creates and initializes SearchIndex synchronously
2. Calls workspace.setSearchIndex(searchIndex)
3. setSearchIndex() creates SearchRequestProcessor
4. announceSearchIndexReady() emits events AFTER both exist

Result: All queries take the PROCESSING_IMMEDIATELY path; WAITING path never executes.

## Impact

- **Lines removed**: ~665 lines (5 files deleted, 4 files simplified)
- **Complexity removed**: Entire queueing/event handling/replacement layer
- **Risk**: LOW - removing unused code paths
- **Testing**: Integration tests verify search/lookup still work

## Files Changed

### Delete (5 files)
- PendingQueryManager.kt
- PendingQueryManagerImpl.kt
- PendingQueryManagerResponse.kt
- QueryRequest.kt (SearchQueryRequest, LookupQueryRequest, UpdateReplacementStrategy)
- PendingQueryManagerImplTest.kt

### Modify (4 files)
- SearchRequestProcessorImpl.kt - Direct SearchIndex calls
- SearchRequestProcessorFactoryImpl.kt - Pass SearchIndex instead of creating PendingQueryManager
- SearchRequestProcessor.kt - Change search() to suspend fun
- SearchRequestConverterImplTest.kt - Update mock

### Keep Unchanged
- WorkspaceStateMarker (SearchIsReady, LookupIsReady)
- EventType (SearchReady, LookupReady)
- SearchReadyEvent, LookupReadyEvent
- Initializer (emits events)

## Implementation Steps

1. Modify SearchRequestProcessorImpl - direct SearchIndex calls
2. Update SearchRequestProcessorFactoryImpl - pass SearchIndex
3. Update SearchRequestProcessor interface - suspend fun search()
4. Update test mocks
5. Check search() callers for suspend compatibility
6. Delete 5 files
7. Verify no remaining references
8. Compile and test

See detailed steps in: `plan_detailed.md`

## Documentation Files

- `PLANNER__PUBLIC.md` - High-level decisions and approach
- `PLANNER__PRIVATE.md` - Analysis notes and findings
- `plan_detailed.md` - Step-by-step implementation guide
- `files_affected.md` - Complete file list with changes
- `README.md` - This summary

## Next Steps

Ready for implementation. Follow `plan_detailed.md` step by step.
