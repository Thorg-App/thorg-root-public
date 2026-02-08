# Ancestor Titles in Search - Implementation Summary

## Overview

Implemented the ability to search notes by their ancestor titles. This allows users to find notes by searching for the title of any ancestor note in the hierarchy.

## Key Changes

### 1. NoteNameIndex Extensions
- Added `ancestorsAndMe(note: Note): List<Note>` - returns list of notes from root ancestor to the given note
- Added `descendantsOf(note: Note): List<Note>` - returns all descendants of a note recursively

### 2. Search Index Fields
- Added `TITLE_WITH_ANCESTORS` - searchable field containing ancestor titles joined with "/"
- Added `TITLE_WITH_ANCESTORS_EXACT` - exact match variant for phrase searches
- Both fields are populated in `IndexDocumentFactory.buildDocument()`

### 3. Search Boost Configuration
- Added `ANCESTOR_TITLE_BOOST_SCALE_FACTOR = 0.8f` - ancestor titles score slightly lower than direct title matches
- Added `titleWithAncestorsBoost` and `titleWithAncestorsExactBoost` properties to `SearchBoostConfig`

### 4. Descendant Re-indexing
- Created `DescendantNotifierToReindex` class that detects title changes and queues descendants for re-indexing
- Wired into `FileChangeEventProcessorL0.processInternal()` as the FIRST operation (before index updates)
- When a note's title changes, all descendants are automatically re-indexed to update their `TITLE_WITH_ANCESTORS` field

## Files Modified

### Production Code
- `NoteNameIndex.kt` - interface additions
- `NoteNameIndexImpl.kt` - implementations of ancestorsAndMe/descendantsOf
- `AbstractNote.kt` - delegation methods
- `IndexDocumentFieldName.kt` - new field enums
- `SearchBoostConfig.kt` - boost configuration
- `SearchBoostConfigExtensions.kt` - getBoostForField cases
- `QueryFactory.kt` - added to FIELD_NAMES_THAT_WE_SEARCH_AGAINST
- `IndexDocumentFactory.kt` - NoteNameIndex dependency, field population
- `FileChangeEventProcessorL0.kt` - descendant notifier integration
- `Initializer.kt` - wiring
- `DescendantNotifierToReindex.kt` - NEW

### Test Code
- `NoteNameIndexAncestorDescendantTest.kt` - unit tests for ancestorsAndMe/descendantsOf
- `AncestorTitleSearchIntegTest.kt` - integration tests for searching by ancestor titles
- `DescendantReindexOnTitleChangeIntegTest.kt` - integration tests for re-indexing behavior
- Updated FakeNoteNameIndex implementations in two test files

## Design Decisions

1. **Spelling**: Used "Descendant" (not "Descendent") consistently
2. **Wiring location**: `DescendantNotifierToReindex` wired in `Initializer.kt` only (not in `ThorgKernelBuilder.kt`)
3. **Processing order**: Descendant notification happens BEFORE index updates to access previous state from PathToNoteMap
4. **Test assertions**: Integration tests use `shouldContain` rather than exact size assertions due to prepopulated workspace

## Testing

All tests pass:
- Unit tests for hierarchy traversal methods
- Integration tests for ancestor title search
- Integration tests for descendant re-indexing on title change
