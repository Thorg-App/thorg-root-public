# Implementation Plan: Ancestor Titles in Search

## Problem Understanding

**Goal:** Enable searching notes by their ancestor titles (e.g., searching "Parent Title" finds child notes) with automatic descendant re-indexing when titles change.

**Key Constraints:**
- Must use existing patterns (event system, staging area, manual file changes emitter)
- Re-index detection must happen BEFORE index updates (to access previous state)
- Boost values must be scaled down from direct title matches (0.8 factor)
- Thread safety via mutex (existing pattern in NoteNameIndex)

**Assumptions:**
- Maximum hierarchy depth ~20 levels (per non-goals)
- Stub notes return their note name segment as title (existing behavior)
- Multi-vault scenarios: pick consistent parent (same vault preferred)

---

## High-Level Architecture

```
┌─────────────────────────────────────────────────────────────────────────┐
│                          Search Query Flow                               │
├─────────────────────────────────────────────────────────────────────────┤
│  User searches "GP Title"                                                │
│       ↓                                                                  │
│  QueryFactory builds query with FIELD_NAMES_THAT_WE_SEARCH_AGAINST      │
│       ↓                                                                  │
│  Lucene matches TITLE_WITH_ANCESTORS field containing "GP Title/..."    │
│       ↓                                                                  │
│  Results ranked with titleWithAncestorsBoost (= titleBoost * 0.8)       │
└─────────────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────────────┐
│                     Index Update Flow (Title Change)                     │
├─────────────────────────────────────────────────────────────────────────┤
│  File change event (note modified)                                       │
│       ↓                                                                  │
│  FileChangeEventProcessorL0.processInternal()                           │
│       ↓                                                                  │
│  [NEW] DescendentNotifierToReindex.notifyDescendentsIfNeeded()          │
│       ├── Compare newNote.title vs pathToNoteMap[path].title            │
│       ├── If changed: noteNameIndex.descendentsOf(note)                 │
│       └── ManualFileChangesEventEmitter.emitFilesModified(descendants)  │
│       ↓                                                                  │
│  Continue with existing index updates                                    │
│       ↓                                                                  │
│  SearchIndex receives note with TITLE_WITH_ANCESTORS field              │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## Implementation Phases

### Phase 1: NoteNameIndex Extensions (Foundation)

**Goal:** Add hierarchy traversal methods to enable building ancestor paths.

**Components Affected:**
- `NoteNameIndex.kt` (interface)
- `NoteNameIndexImpl.kt` (implementation)
- `AbstractNote.kt` (delegation)
- `Note.kt` (interface - optional, could just be on AbstractNote)

**Key Steps:**

1. **Add interface methods to `NoteNameIndex`:**
   ```kotlin
   // In NoteNameIndex.kt, add after parentsOf:

   /**
    * Returns the ancestor chain from rootmost ancestor to self (inclusive).
    * For a note like `grandparent.parent.child`, returns [grandparent, parent, child].
    *
    * In multi-vault scenarios where a note has multiple parents, picks
    * the parent from the same vault as the note (if exists), otherwise arbitrary.
    */
   suspend fun ancestorsAndMe(note: Note): List<Note>

   /**
    * Returns all descendants of the given note recursively.
    * Warning: Can be expensive for notes with many descendants.
    * Excludes self.
    */
   suspend fun descendentsOf(note: Note): List<Note>
   ```

2. **Implement in `NoteNameIndexImpl`:**
   ```kotlin
   override suspend fun ancestorsAndMe(note: Note): List<Note> =
     mutex.withLock {
       buildAncestorChain(note)
     }

   private fun buildAncestorChain(note: Note): List<Note> {
     val result = mutableListOf<Note>()
     var current: Note? = note

     while (current != null) {
       result.add(0, current)  // Prepend to get root-first order
       // Pick parent from same vault if available
       val parents = getNotesFor(current.parentNoteNameLowercase)
       current = parents.find { it.vault == note.vault } ?: parents.firstOrNull()
     }

     return result
   }

   override suspend fun descendentsOf(note: Note): List<Note> =
     mutex.withLock {
       collectDescendants(note)
     }

   private fun collectDescendants(note: Note): List<Note> {
     val result = mutableListOf<Note>()
     val worklist = ArrayDeque<Note>()

     // Seed with immediate children
     rawLogic.getFromChildIndex(note.noteNameLowercase)?.let { worklist.addAll(it) }

     while (worklist.isNotEmpty()) {
       val current = worklist.removeFirst()
       result.add(current)
       rawLogic.getFromChildIndex(current.noteNameLowercase)?.let { worklist.addAll(it) }
     }

     return result
   }
   ```

3. **Add delegation methods in `AbstractNote`:**
   ```kotlin
   // In AbstractNote.kt, after children()/parents():

   /**
    * Returns ancestors from root to self.
    * Warning: Can be expensive for deep hierarchies.
    */
   suspend fun ancestorsAndMe(): List<Note> = noteNameIndex.ancestorsAndMe(this)

   /**
    * Returns all descendants recursively.
    * Warning: Can be expensive for notes with many descendants.
    */
   suspend fun descendents(): List<Note> = noteNameIndex.descendentsOf(this)
   ```

**Dependencies:** None

**Verification:**
- Unit tests for `ancestorsAndMe` with various hierarchy depths
- Unit tests for `descendentsOf` including empty case
- Multi-vault tests for parent selection

---

### Phase 2: Search Index Fields

**Goal:** Add indexed fields for ancestor title concatenation.

**Components Affected:**
- `IndexDocumentFieldName.kt`
- `SearchBoostConfig.kt`
- `SearchBoostConfigExtensions.kt`
- `IndexDocumentFactory.kt`
- `QueryFactory.kt`

**Key Steps:**

1. **Add enum values to `IndexDocumentFieldName`:**
   ```kotlin
   // In IndexDocumentFieldName.kt, after TITLE_EXACT:

   /**
    * Concatenated ancestor titles with `/` separator.
    * Format: "GrandparentTitle/ParentTitle/NoteTitle"
    * Enables searching notes by any ancestor's title.
    */
   TITLE_WITH_ANCESTORS("title_with_ancestors", AnalyzerType.CONTENT),

   /**
    * Exact match field for ancestor title path.
    * Uses WhitespaceExactAnalyzer - splits on whitespace and `/` but preserves
    * compound terms within path segments.
    */
   TITLE_WITH_ANCESTORS_EXACT("title_with_ancestors_exact", AnalyzerType.WHITESPACE_EXACT),
   ```

2. **Update `SearchBoostConfig`:**
   ```kotlin
   // In SearchBoostConfig.kt, add constant and properties:

   companion object {
     /** Ancestor title matches are less specific than direct title matches */
     const val ANCESTOR_TITLE_BOOST_SCALE_FACTOR = 0.8f

     // ... existing companion methods
   }

   // In constructor parameters, add after titleExactBoost:
   val titleWithAncestorsBoost: Float = titleBoost * ANCESTOR_TITLE_BOOST_SCALE_FACTOR,
   val titleWithAncestorsExactBoost: Float = titleExactBoost * ANCESTOR_TITLE_BOOST_SCALE_FACTOR,
   ```

3. **Update `SearchBoostConfigExtensions.getBoostFor`:**
   ```kotlin
   // Add cases for new fields:
   IndexDocumentFieldName.TITLE_WITH_ANCESTORS -> titleWithAncestorsBoost
   IndexDocumentFieldName.TITLE_WITH_ANCESTORS_EXACT -> titleWithAncestorsExactBoost
   ```

4. **Update `IndexDocumentFactory.buildDocument`:**
   ```kotlin
   // After existing title fields, add:

   val titleWithAncestors = note.ancestorsAndMe()
     .map { it.title }
     .joinToString("/")

   doc.add(typicalTextField(IndexDocumentFieldName.TITLE_WITH_ANCESTORS, titleWithAncestors))
   doc.add(exactMatchField(IndexDocumentFieldName.TITLE_WITH_ANCESTORS_EXACT, titleWithAncestors))
   ```

5. **Update `QueryFactory.FIELD_NAMES_THAT_WE_SEARCH_AGAINST`:**
   ```kotlin
   // Add to the list:
   IndexDocumentFieldName.TITLE_WITH_ANCESTORS,
   IndexDocumentFieldName.TITLE_WITH_ANCESTORS_EXACT,
   ```

**Dependencies:** Phase 1 (ancestorsAndMe method)

**Verification:**
- Build compiles with no `when` exhaustiveness errors
- Integration test: search ancestor title finds descendant

---

### Phase 3: Descendant Re-indexing

**Goal:** Automatically re-index descendants when a note's title changes.

**Components Affected:**
- New: `DescendentNotifierToReindex.kt`
- `FileChangeEventProcessorL0.kt`
- `ThorgKernelBuilder.kt`

**Key Steps:**

1. **Create `DescendentNotifierToReindex` class:**
   ```kotlin
   // New file: thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/DescendentNotifierToReindex.kt

   package com.thorg.core.index.fileChangeProcessor

   import com.asgard.core.annotation.AnchorPoint
   import com.asgard.core.out.OutFactory
   import com.asgard.core.out.Val
   import com.asgard.core.out.ValType
   import com.thorg.core.data.PathToNoteMap
   import com.thorg.core.data.core.Note
   import com.thorg.core.index.nameIndex.NoteNameIndex
   import com.thorg.core.mutate.impl.ManualFileChangesEventEmitter

   /**
    * Detects title changes and queues descendants for re-indexing.
    *
    * Must be called BEFORE index updates to access previous note state
    * from PathToNoteMap.
    */
   @AnchorPoint("anchor_point.GENERATE_NEW_ID.E")
   class DescendentNotifierToReindex(
     private val pathToNoteMap: PathToNoteMap,
     private val noteNameIndex: NoteNameIndex,
     private val manualFileChangesEventEmitter: ManualFileChangesEventEmitter,
     private val outFactory: OutFactory,
   ) {
     private val out = outFactory.getOutForClass(DescendentNotifierToReindex::class)

     /**
      * Check added/modified notes for title changes and queue descendants.
      *
      * @param addedOrModifiedNotes The NEW note data (not yet in indexes)
      */
     suspend fun notifyDescendentsIfNeeded(addedOrModifiedNotes: List<Note>) {
       for (note in addedOrModifiedNotes) {
         val previousNote = pathToNoteMap.getNoteForFileIfExists(note.filePath)
         val shouldReindex = shouldReindexDescendants(note, previousNote)

         if (shouldReindex) {
           queueDescendantsForReindex(note)
         }
       }
     }

     private suspend fun shouldReindexDescendants(
       newNote: Note,
       previousNote: Note?,
     ): Boolean = when {
       // Note existed and title changed
       previousNote != null -> previousNote.title != newNote.title

       // New note created - check if stub existed at this name
       else -> {
         val existingNotes = noteNameIndex.notesForName(newNote.noteNameLowercase)
         existingNotes.any { it.isStub }
       }
     }

     private suspend fun queueDescendantsForReindex(note: Note) {
       val descendants = noteNameIndex.descendentsOf(note)
       val realDescendants = descendants.filterNot { it.isStub }

       if (realDescendants.isNotEmpty()) {
         out.debug("queuing_descendants_for_reindex") {
           listOf(
             Val(note.noteNameLowercase, ValType.NOTE_NAME, "parent"),
             Val(realDescendants.size, ValType.COUNT, "descendant_count"),
           )
         }

         manualFileChangesEventEmitter.emitFilesModified(
           realDescendants.map { it.filePath }
         )
       }
     }
   }
   ```

2. **Modify `FileChangeEventProcessorL0`:**
   ```kotlin
   // Add constructor parameter:
   private val descendentNotifierToReindex: DescendentNotifierToReindex,

   // In processInternal, BEFORE updateFileToNoteMap:
   private suspend fun processInternal(events: ShallowParsedFileChangeEvents): List<StagedEntryProcessedEvent> {
     // Notify descendants BEFORE updating indexes
     // (needs access to previous state via pathToNoteMap)
     descendentNotifierToReindex.notifyDescendentsIfNeeded(events.notesThatExist)

     val removedNotes = updateFileToNoteMap(events)
     val nameIndexUpdateResult = updateNoteNameIndex(events)
     // ... rest unchanged
   }
   ```

3. **Wire up in `Initializer.kt`:**

   **Location Found:** FileChangeEventProcessorL0 is instantiated in `Initializer.kt` at line ~377:
   ```kotlin
   // File: thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/lifecycle/init/Initializer.kt
   // Around line 377

   val fileChangeEventProcessorL1 =
     FileChangeEventProcessorL1(
       FileChangeEventProcessorL0(
         outFactory,
         pathToNoteMap,
         searchIndex,
         workspaceSupporters.noteNameIndex,
         workspaceSupporters.noteIdIndex,
         workspaceSupporters.markdownResolutionProcessor,
         fileChangeEventShallowParser,
       ),
       eventSystem = eventSystem,
       processingDecider = ProcessingDecider(isVaultChecker),
     )
   ```

   **Changes needed:**
   1. Create `DescendentNotifierToReindex` instance before the FileChangeEventProcessorL0 construction
   2. Pass it as a new constructor parameter to FileChangeEventProcessorL0

   ```kotlin
   // In Initializer.kt, before fileChangeEventProcessorL1:
   val descendentNotifierToReindex = DescendentNotifierToReindex(
     pathToNoteMap = pathToNoteMap,
     noteNameIndex = workspaceSupporters.noteNameIndex,
     manualFileChangesEventEmitter = manualFileChangesEventEmitter, // Need to verify if available here
     outFactory = outFactory,
   )

   val fileChangeEventProcessorL1 =
     FileChangeEventProcessorL1(
       FileChangeEventProcessorL0(
         outFactory,
         pathToNoteMap,
         searchIndex,
         workspaceSupporters.noteNameIndex,
         workspaceSupporters.noteIdIndex,
         workspaceSupporters.markdownResolutionProcessor,
         fileChangeEventShallowParser,
         descendentNotifierToReindex,  // NEW PARAMETER
       ),
       // ...
     )
   ```

   **Verified:** `manualFileChangesEventEmitter` is available via `internalObjects.manualFileChangesEventEmitter` in the `setupIndexUpdateListener` method where `FileChangeEventProcessorL0` is created. The wiring can access:
   - `internalObjects.manualFileChangesEventEmitter`
   - `workspaceSupporters.noteNameIndex`
   - `workspaceSupporters.pathToNoteMap`

**Dependencies:** Phase 1 (descendentsOf method)

**Verification:**
- Integration test: modify parent title, verify child's TITLE_WITH_ANCESTORS updates
- Integration test: create real note over stub, verify descendants re-indexed
- Integration test: modify note without title change, verify NO descendant re-indexing

---

### Phase 4: Testing

**Goal:** Comprehensive test coverage for all new functionality.

**Test Files to Create:**

1. **`NoteNameIndexAncestorDescendantTest.kt`** (Unit)
   - Test `ancestorsAndMe` with single note (no ancestors)
   - Test `ancestorsAndMe` with 2-level hierarchy
   - Test `ancestorsAndMe` with 5-level hierarchy
   - Test `ancestorsAndMe` with multi-vault parents (same vault preferred)
   - Test `descendentsOf` with no children
   - Test `descendentsOf` with immediate children only
   - Test `descendentsOf` with deep hierarchy
   - Test `descendentsOf` with branching hierarchy

2. **`AncestorTitleSearchIntegTest.kt`** (Integration)
   ```kotlin
   @OptIn(ExperimentalKotest::class)
   class AncestorTitleSearchIntegTest : ThorgKernelDescribeSpec({
     describe("Search by ancestor title").config(isIntegTestEnabled()) {

       describe("GIVEN note hierarchy grandparent.parent.child with titles") {
         // Create notes with specific titles
         // kernel.awaitZeroOutstandingEventsWithoutDelay()

         it("WHEN searching grandparent title THEN should find child") {
           // Verify child appears in results
         }

         it("WHEN searching parent title THEN should find child") {
           // Verify child appears in results
         }
       }

       describe("GIVEN hierarchy with stub ancestor") {
         // Create note.child where note.md doesn't exist

         it("WHEN searching stub's derived title THEN should find child") {
           // Stubs use note name as title
         }
       }
     }
   })
   ```

3. **`DescendantReindexOnTitleChangeIntegTest.kt`** (Integration)
   ```kotlin
   @OptIn(ExperimentalKotest::class)
   class DescendantReindexOnTitleChangeIntegTest : ThorgKernelDescribeSpec({
     describe("Descendant re-indexing").config(isIntegTestEnabled()) {

       describe("GIVEN parent with children") {
         it("WHEN parent title changes THEN children re-indexed with new ancestor path") {
           // 1. Create parent with title "Original"
           // 2. Create child
           // 3. awaitZeroOutstandingEventsWithoutDelay()
           // 4. Modify parent title to "Changed"
           // 5. awaitZeroOutstandingEventsWithoutDelay()
           // 6. Search "Changed" should find child
           // 7. Search "Original" should NOT find child
         }
       }

       describe("GIVEN stub with descendants") {
         it("WHEN real note created at stub path THEN descendants re-indexed") {
           // Similar flow
         }
       }

       describe("GIVEN parent modified without title change") {
         it("THEN descendants should NOT be re-indexed") {
           // Verify no spurious re-indexing
         }
       }
     }
   })
   ```

**Dependencies:** All previous phases

---

### Phase 5: Documentation (Optional but Recommended)

**Goal:** Create thorg-vault note for feature documentation.

**File:** `${THORG_VAULT}/t.int.vsc.feature.ancestor-titles-in-search.md`

**Content:**
- Feature description
- Behavior examples
- Implementation anchor points referencing:
  - NoteNameIndex.ancestorsAndMe
  - NoteNameIndex.descendentsOf
  - DescendentNotifierToReindex
  - IndexDocumentFieldName.TITLE_WITH_ANCESTORS

---

## Technical Considerations

### Thread Safety
- NoteNameIndex already uses mutex - new methods follow same pattern
- DescendentNotifierToReindex doesn't need own mutex; operates on existing thread-safe components

### Performance
- `ancestorsAndMe`: O(depth) where depth typically < 10
- `descendentsOf`: O(descendants) - acceptable for re-indexing use case; warned in KDoc
- Re-index events deduplicated by staging area

### Error Handling
- Stub note title lookup gracefully returns note name segment (existing behavior)
- Missing notes in hierarchy simply terminate the chain

### Edge Cases
- Root note (no ancestors): `ancestorsAndMe` returns single-element list
- Childless note: `descendentsOf` returns empty list
- Cyclic references: Not possible in file-based hierarchy (enforced by note naming)

---

## Open Questions / Decisions Needed

**#QUESTION_FOR_HUMAN:**

1. **Anchor point generation**: The spec mentions `anchor_point.create` for generating anchor points. What is the process for generating a new anchor point ID? Should I use a specific tool or format?

**RESOLVED:**
- **ManualFileChangesEventEmitter availability**: Verified available via `internalObjects.manualFileChangesEventEmitter` in the `setupIndexUpdateListener` method scope.

---

## Summary of File Changes

| File | Change Type | Description |
|------|-------------|-------------|
| `NoteNameIndex.kt` | Modify | Add `ancestorsAndMe`, `descendentsOf` interface methods |
| `NoteNameIndexImpl.kt` | Modify | Implement new methods with mutex protection |
| `AbstractNote.kt` | Modify | Add delegation methods |
| `IndexDocumentFieldName.kt` | Modify | Add TITLE_WITH_ANCESTORS, TITLE_WITH_ANCESTORS_EXACT enums |
| `SearchBoostConfig.kt` | Modify | Add ANCESTOR_TITLE_BOOST_SCALE_FACTOR, new boost properties |
| `SearchBoostConfigExtensions.kt` | Modify | Add cases for new fields in getBoostFor |
| `IndexDocumentFactory.kt` | Modify | Build TITLE_WITH_ANCESTORS field |
| `QueryFactory.kt` | Modify | Add new fields to FIELD_NAMES_THAT_WE_SEARCH_AGAINST |
| `DescendentNotifierToReindex.kt` | **New** | Title change detection and descendant queuing |
| `FileChangeEventProcessorL0.kt` | Modify | Inject and call DescendentNotifierToReindex |
| `Initializer.kt` | Modify | Wire DescendentNotifierToReindex into FileChangeEventProcessorL0 |
| `NoteNameIndexAncestorDescendantTest.kt` | **New** | Unit tests |
| `AncestorTitleSearchIntegTest.kt` | **New** | Integration tests |
| `DescendantReindexOnTitleChangeIntegTest.kt` | **New** | Integration tests |
