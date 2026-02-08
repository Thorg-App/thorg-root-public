# Private Research Notes: Operation Reordering Analysis

## Key Discovery Log

### 1. extractDeletedNoteIds Pre-computation
The critical insight is that `extractDeletedNoteIds` is called BEFORE any mutations happen. This means it captures the state of `pathToNoteMap` before any updates, and the result is stored in `indexUpdateRequest`. This makes moving `updateFileToNoteMap` to first position SAFE.

### 2. Search-to-NoteIdIndex Dependency
Found in `SearchQueryExecutorImpl.getNoteForResult()` at line 209:
```kotlin
val note = this.noteIdIndex.getById(result.id)
```

This creates a cross-index read dependency:
- Lucene returns note IDs
- Those IDs are looked up in noteIdIndex
- If ID not found, code gracefully handles with null and logging

This is the ONLY potential issue with the reordering - but it's already handled gracefully.

### 3. Comment About Markdown Processor
Found comment: `// We want the Markdown processor to happen after note name index update.`
This is because `SingleNoteResolutionProcessor` takes `NoteNameIndex` as a dependency and uses it during processing.

### 4. Thread Model
`BackgroundFileChangeProcessorCoroutine` processes events serially in a single coroutine. No parallel execution of `processPostUpdatedFieldMutation`.

## What Was NOT Found

1. No evidence of `searchIndex` depending on `pathToNoteMap` state
2. No evidence of `noteNameIndex` depending on `pathToNoteMap` state
3. No cross-index locks or transactions

## Questions That Arose During Research

Q1: Could there be consumers of `pathToNoteMap` that also read from search index?
A1: Yes, but they would see eventually consistent data. This is acceptable.

Q2: What about the markdown resolution processor - does it use pathToNoteMap?
A2: Searched for `pathToNoteMap|PathToNoteMap` in markdown folder - no results. It uses noteNameIndex instead.

## Files Examined (in order)
1. FileChangeEventProcessorL0.kt - main file under analysis
2. NameIndexUpdateResult.kt - to understand stubChanges
3. NoteIdIndex.kt and NoteIdIndexImpl - to understand update method
4. MarkdownResolutionProcessorImpl.kt - to understand markdown dependencies
5. SingleNoteResolutionProcessor.kt - to trace noteNameIndex dependency
6. PathToNoteMapImpl.kt - to verify thread safety
7. SearchIndexImpl.kt - to understand Lucene integration
8. SearchQueryExecutorImpl.kt - CRITICAL: found noteIdIndex.getById dependency
9. BackgroundFileChangeProcessorCoroutine.kt - to understand execution model

## Potential Test Scenarios to Verify Safety

1. Add note -> immediate search should find it (after full update)
2. Delete note -> search should not return stale result (or handle gracefully)
3. Modify note -> search should show updated content
4. Concurrent search during update window -> no crashes, graceful degradation

## Performance Implication

Moving searchIndex update to last means:
- pathToNoteMap available sooner (for note lookups by path)
- noteNameIndex available sooner (for name resolution)
- noteIdIndex available sooner (for ID lookups)
- Only search is delayed

This should improve perceived responsiveness for non-search operations.
