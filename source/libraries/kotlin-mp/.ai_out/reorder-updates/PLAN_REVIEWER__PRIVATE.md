# PLAN_REVIEWER Private Notes

## Analysis Summary

### Verified Claims

1. **extractDeletedNoteIds is pre-computed**: VERIFIED
   - Line 68-72 in FileChangeEventProcessorL0.kt: `indexUpdateRequest` is created BEFORE any mutations
   - `extractDeletedNoteIds` reads from `pathToNoteMap.getNoteForFileIfExists()` (line 149)
   - This happens before `updateFileToNoteMap` mutates pathToNoteMap

2. **No other operation reads from pathToNoteMap after mutations**: VERIFIED
   - `searchIndex.updateIndexThreadSafe` uses pre-computed `indexUpdateRequest`
   - `updateNoteNameIndex` uses `events` directly (not pathToNoteMap)
   - `noteIdIndex.update` uses `indexUpdateRequest` and `stubChanges`
   - `updateMarkdownResolutionProcessor` uses passed parameters

3. **FrontMatterUpdatedFieldLogic uses pathToNoteMap**: NOTED
   - Line 158: `pathToNoteMap.getNoteForFileIfExists(parsedNote.filePath)`
   - BUT this runs BEFORE `processPostUpdatedFieldMutation` (see line 53)
   - So this is NOT affected by reordering within processPostUpdatedFieldMutation

4. **Error handling in getNoteForResult**: VERIFIED
   - Lines 211-235: Logs error but returns null, gracefully degrading
   - toSearchResult (line 173) handles null by returning null
   - toSearchResults filters nulls with filterNotNull() (line 161)

### Dependency Validation

| Dependency | Verified | Notes |
|------------|----------|-------|
| updateNoteNameIndex -> noteIdIndex.update | YES | stubChanges data dependency (line 80) |
| updateNoteNameIndex -> updateMarkdownResolutionProcessor | YES | Comment on line 85 + SingleNoteResolutionProcessor takes NoteNameIndex |
| updateFileToNoteMap -> updateMarkdownResolutionProcessor | YES | removedNotes data dependency (line 88) |

### Thread Safety

- Each index has its own mutex: PathToNoteMapImpl, SearchIndexImpl, NoteNameIndexImpl
- No cross-index atomic transactions exist currently
- The reordering does NOT introduce new concurrency issues

### Missing from PLANNER Analysis

1. No mention of `logDebugJustProcessed` position - should stay after business logic but before search index?
2. No explicit analysis of return value `events.toProcessedEvents()` - no dependencies there
3. No mention of error propagation if search index update fails (at end now, so other indexes already updated)

### Risk Assessment

The PLANNER's risk assessment is reasonable. The key insight is:
- Current order: search index first, so stale data in other indexes during search index update
- Proposed order: search index last, so stale search results during update

Both have eventual consistency windows. The proposed order is arguably better for perceived responsiveness.
