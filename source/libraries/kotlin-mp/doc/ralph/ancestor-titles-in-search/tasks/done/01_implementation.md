# Phase 01: Implementation

## Objective

Implement ancestor titles in search index with automatic descendant re-indexing when titles change.

## Prerequisites

- None (this is the first and only phase)

## Scope

### In Scope

1. **NoteNameIndex extensions**:
   - Add `ancestorsAndMe(note: Note): List<Note>` - returns ancestors from root to self (inclusive)
   - Add `descendentsOf(note: Note): List<Note>` - returns all descendants recursively (excludes self)
   - Add corresponding methods to `AbstractNote` that delegate to these

2. **Search index fields**:
   - Add `TITLE_WITH_ANCESTORS` enum value to `IndexDocumentFieldName` with `AnalyzerType.CONTENT`
   - Add `TITLE_WITH_ANCESTORS_EXACT` enum value with `AnalyzerType.WHITESPACE_EXACT`
   - Update `IndexDocumentFactory` to populate these fields (concatenate `ancestorsAndMe` titles with `/`)
   - Update `QueryFactory.FIELD_NAMES_THAT_WE_SEARCH_AGAINST` to include new fields

3. **Boost configuration**:
   - Add `ANCESTOR_TITLE_BOOST_SCALE_FACTOR = 0.8f` constant to `SearchBoostConfig`
   - Add `titleWithAncestorsBoost: Float = titleBoost * ANCESTOR_TITLE_BOOST_SCALE_FACTOR`
   - Add `titleWithAncestorsExactBoost: Float = titleExactBoost * ANCESTOR_TITLE_BOOST_SCALE_FACTOR`
   - Update `SearchBoostConfigExtensions.getBoostFor()` to handle new fields

4. **DescendentNotifierToReindex**:
   - Create new class in `thorgCore/.../index/fileChangeProcessor/`
   - Inject into `FileChangeEventProcessorL0` (called BEFORE index updates)
   - Wire up in `ThorgKernelBuilder`
   - Logic:
     - For each added/modified note, check if title changed from previous state (via `pathToNoteMap`)
     - If note didn't exist but stub existed at that name → queue descendants for re-index
     - If note existed and title changed → queue descendants for re-index
     - Use `ManualFileChangesEventEmitter` to emit `IndexIntent.TO_INDEX` events

5. **Tests**:
   - Unit tests for `ancestorsAndMe` and `descendentsOf` in NoteNameIndex
   - Integration test for search by ancestor title
   - Integration test for descendant re-indexing on title change
   - Integration test for stub-to-real note transition

6. **Documentation**:
   - Create `$THORG_VAULT/t.int.vsc.feature.ancestor-titles-in-search.md`
   - Use `anchor_point.create` to generate anchor points
   - Reference implementation and test locations from the note

### Out of Scope

- UI changes to display ancestor paths
- Performance optimization for very deep hierarchies
- Changing existing title field behavior

## Implementation Guidance

### File Locations

| Component | File Path |
|-----------|-----------|
| NoteNameIndex interface | `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/nameIndex/NoteNameIndex.kt` |
| NoteNameIndexImpl | `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/nameIndex/impl/NoteNameIndexImpl.kt` |
| AbstractNote | `thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/AbstractNote.kt` |
| IndexDocumentFieldName | `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/data/IndexDocumentFieldName.kt` |
| IndexDocumentFactory | `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/IndexDocumentFactory.kt` |
| SearchBoostConfig | `thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/config/SearchBoostConfig.kt` |
| SearchBoostConfigExtensions | `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/queryExecutor/SearchBoostConfigExtensions.kt` |
| QueryFactory | `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/queryExecutor/QueryFactory.kt` |
| FileChangeEventProcessorL0 | `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/FileChangeEventProcessorL0.kt` |
| ManualFileChangesEventEmitter | `thorgCore/src/jvmMain/kotlin/com/thorg/core/mutate/impl/ManualFileChangesEventEmitter.kt` |
| ThorgKernelBuilder | `thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/impl/ThorgKernelBuilder.kt` |

### Key Patterns to Follow

1. **ancestorsAndMe implementation**: Walk up using `parentsOf()` recursively, prepend each parent, return list with self at end. Handle multi-vault by picking consistent parent (same vault as note if available).

2. **descendentsOf implementation**: Recursively call `childrenOf()` and accumulate. Consider using a worklist algorithm to avoid stack overflow on deep hierarchies.

3. **Title concatenation**: In `IndexDocumentFactory`, get `ancestorsAndMe()` list, map to titles, join with `/`:
   ```kotlin
   val titleWithAncestors = note.ancestorsAndMe()
       .map { it.title }
       .joinToString("/")
   ```

4. **DescendentNotifierToReindex detection logic**:
   ```kotlin
   // Called with the NEW note data, before indexes are updated
   fun notifyDescendentsIfNeeded(addedOrModifiedNotes: List<Note>) {
       for (note in addedOrModifiedNotes) {
           val previousNote = pathToNoteMap.getNoteByPath(note.file.path)
           val shouldReindex = when {
               // Note didn't exist, check if stub existed
               previousNote == null -> {
                   val stubOrNull = noteNameIndex.notesForName(note.noteNameLowercase)
                       .firstOrNull { it.isStub }
                   stubOrNull != null
               }
               // Note existed, check if title changed
               else -> previousNote.title != note.title
           }
           if (shouldReindex) {
               val descendants = noteNameIndex.descendentsOf(note)
               // Queue for re-indexing via event system
               manualFileChangesEventEmitter.emitFilesModified(
                   descendants.filterNot { it.isStub }.map { it.file.path }
               )
           }
       }
   }
   ```

5. **Warning on descendents()**: Add KDoc warning that operating on returned list can be expensive for notes with many descendants.

### Testing Approach

- **Unit tests**: Test `ancestorsAndMe` and `descendentsOf` with various hierarchy depths
- **Search integration tests**: Create notes with hierarchy, verify searching ancestor title finds descendants
- **Re-index integration tests**:
  - Modify parent title, verify child's `TITLE_WITH_ANCESTORS` updates
  - Create real note over stub, verify descendants re-indexed
  - Modify note without title change, verify NO descendant re-indexing

## Acceptance Criteria

- [ ] `ancestorsAndMe()` returns correct ancestor chain from root to self
- [ ] `descendentsOf()` returns all descendants without including self
- [ ] `TITLE_WITH_ANCESTORS` field indexed correctly with `/`-separated ancestor titles
- [ ] `TITLE_WITH_ANCESTORS_EXACT` field indexed with whitespace-only analyzer
- [ ] Search query matches new fields with correct boost values
- [ ] Title change triggers descendant re-indexing
- [ ] Stub-to-real transition triggers descendant re-indexing
- [ ] No re-indexing when title unchanged
- [ ] Documentation note created with anchor points
- [ ] All tests pass

## Notes

- The `ANCESTOR_TITLE_BOOST_SCALE_FACTOR` of 0.8 means ancestor title matches score lower than direct title matches, which is the desired ranking behavior.
- Stub notes return their note name segment as title (e.g., `a.b.c` stub returns "c"), so they integrate seamlessly.
- Re-index events go through the staging area, so they don't block the current indexing cycle and benefit from deduplication.
