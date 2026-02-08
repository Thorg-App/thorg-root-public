# Plan Review: Ancestor Titles in Search

## Executive Summary

The implementation plan is well-structured and demonstrates solid understanding of the codebase patterns. The phased approach is logical with correct dependency ordering. However, there are a few technical issues that need attention before implementation: incorrect wiring location, missing consideration for the suspend function context in IndexDocumentFactory, and a minor naming inconsistency with the existing codebase.

## Critical Issues (BLOCKERS)

### CRITICAL-1: IndexDocumentFactory.buildDocument is a suspend function but ancestorsAndMe() may need NoteNameIndex access

- **Issue:** The plan adds `note.ancestorsAndMe()` call in `IndexDocumentFactory.buildDocument()`. However, `buildDocument` is a `suspend fun` that operates on a `Note` object. The delegation from `AbstractNote.ancestorsAndMe()` to `noteNameIndex.ancestorsAndMe(this)` requires the `AbstractNote` to have access to `NoteNameIndex`.

- **Impact:** Looking at `AbstractNote`, the delegation methods like `children()` and `parents()` already delegate to `noteNameIndex`. The plan correctly identified this pattern. **NOT A BLOCKER** - verified AbstractNote already has this pattern.

- **Status:** RESOLVED after code review. AbstractNote already delegates to noteNameIndex for similar methods.

### CRITICAL-2: Wiring location is Initializer.kt, NOT ThorgKernelBuilder.kt

- **Issue:** The plan states "Wire up in `ThorgKernelBuilder.kt`" in Phase 3 but the actual instantiation of `FileChangeEventProcessorL0` is in `Initializer.kt` at line ~377 in the `startFileChangeListener` method.

- **Impact:** The plan body correctly identifies `Initializer.kt` (see lines 349-405 of IMPLEMENTATION_PLAN.md), but the "Summary of File Changes" table at the end lists `ThorgKernelBuilder.kt` and `Initializer.kt` together which is confusing.

- **Recommendation:** Clarify that:
  - `DescendentNotifierToReindex` is instantiated in `Initializer.kt` within `startFileChangeListener()`
  - The `manualFileChangesEventEmitter` is available via `internalObjects.manualFileChangesEventEmitter`
  - The `noteNameIndex` is available via `workspaceSupporters.noteNameIndex` (same as already passed to FileChangeEventProcessorL0)

## Major Concerns

### MAJOR-1: PathToNoteMap lookup uses wrong property name

- **Concern:** The plan shows `pathToNoteMap.getNoteForFileIfExists(note.filePath)` but the actual method signature is `getNoteForFileIfExists(absoluteFilePath: String)` or `getNoteForFileIfExists(filePath: FilePath)`.

- **Why:** `Note.filePath` returns `FilePath`, so `pathToNoteMap.getNoteForFileIfExists(note.filePath)` should work with the overloaded method. However, note that this is looking up by the NEW note's path, which may already have been updated in pathToNoteMap depending on call order.

- **Suggestion:** The plan correctly states this must happen BEFORE `updateFileToNoteMap(events)` in `processInternal()`. Verify the lookup uses the correct method signature and add a comment in code explaining the timing requirement.

### MAJOR-2: Missing consideration for getFromChildIndex private access

- **Concern:** The plan's `collectDescendants` implementation directly calls `rawLogic.getFromChildIndex(...)` but `rawLogic` is a private field in `NoteNameIndexImpl`.

- **Why:** The new `descendentsOf` method cannot access `rawLogic` directly from the interface implementation.

- **Suggestion:** Use the existing `childrenOf` method pattern instead:
  ```kotlin
  private fun collectDescendants(note: Note): List<Note> {
    val result = mutableListOf<Note>()
    val worklist = ArrayDeque<Note>()

    // Use existing childrenOf pattern (via getFromChildIndex internally)
    val initialChildren = rawLogic.getFromChildIndex(note.noteNameLowercase) ?: emptyList()
    worklist.addAll(initialChildren)

    while (worklist.isNotEmpty()) {
      val current = worklist.removeFirst()
      result.add(current)
      rawLogic.getFromChildIndex(current.noteNameLowercase)?.let { worklist.addAll(it) }
    }
    return result
  }
  ```
  This is actually fine since the implementation is INSIDE `NoteNameIndexImpl` where `rawLogic` is accessible.

- **Status:** RESOLVED - implementation is inside NoteNameIndexImpl where rawLogic is accessible.

### MAJOR-3: Potential race condition in stub-to-real detection

- **Concern:** The plan checks `noteNameIndex.notesForName(newNote.noteNameLowercase).any { it.isStub }` to detect stub-to-real transitions. However, by the time `DescendentNotifierToReindex` is called, has the NoteNameIndex already been updated?

- **Why:** Looking at `processInternal()`:
  ```kotlin
  private suspend fun processInternal(events: ShallowParsedFileChangeEvents): List<StagedEntryProcessedEvent> {
    val removedNotes = updateFileToNoteMap(events)
    val nameIndexUpdateResult = updateNoteNameIndex(events)
    // ...
  }
  ```
  The plan inserts the call BEFORE these updates, so `noteNameIndex` still has the old state. This is CORRECT.

- **Status:** RESOLVED - the plan correctly identifies the timing requirement.

## Simplification Opportunities (PARETO)

### PARETO-1: Consider simplifying parent selection in multi-vault

- **Current approach:** "Pick parent from same vault if available"
- **Simpler alternative:** For ancestor title indexing, the specific parent chosen doesn't significantly impact search quality. Consider just using `parents.firstOrNull()` without vault preference.
- **Value:** Simpler implementation, fewer edge cases to test. The ancestor titles just need to be consistent, not necessarily vault-aware.
- **Recommendation:** Keep the vault-aware approach IF it's simple to implement (it is - just one additional filter), but don't over-test multi-vault scenarios for Phase 1.

### PARETO-2: Documentation phase is marked "Optional" - keep it that way

- **Current approach:** Phase 5 is "Optional but Recommended"
- **Suggestion:** Agree - focus on implementation and tests first. Documentation can be a follow-up if time permits.

## Minor Suggestions

### MINOR-1: Naming consistency - "descendents" vs "descendants"

- **Issue:** The plan uses "descendent" (less common spelling) throughout. The codebase comments in `IndexDocumentFieldName` at lines 38-42 already reference this feature without specifying spelling.
- **Suggestion:** Use "descendants" (more common American English spelling) to match Lucene/Java ecosystem conventions.

### MINOR-2: Add @VisibleForTesting to internal helper methods

- **Issue:** The `buildAncestorChain` and `collectDescendants` helper methods are private.
- **Suggestion:** Consider making them `internal` with `@VisibleForTesting` if unit tests need to test them in isolation.

### MINOR-3: Consider adding a depth limit parameter

- **Issue:** The non-goals mention "not optimizing for >20 levels" but there's no explicit protection.
- **Suggestion:** Add a sanity check depth limit (e.g., 100) to prevent potential infinite loops from data corruption, even though "cyclic references not possible" per the plan.

## Strengths

1. **Correct dependency ordering:** Phase 1 (foundation) -> Phase 2 (index fields) -> Phase 3 (re-indexing) -> Phase 4 (tests) is logical and allows incremental verification.

2. **Good use of existing patterns:** The plan correctly identifies:
   - Mutex-based thread safety in NoteNameIndexImpl
   - ManualFileChangesEventEmitter for event-based re-indexing
   - Exhaustive `when` for compile-time safety
   - ThorgKernelDescribeSpec for integration tests

3. **Correct timing analysis:** The plan correctly identifies that title change detection must happen BEFORE index updates to access previous state.

4. **Appropriate scope:** The plan stays focused on the acceptance criteria without scope creep.

5. **Performance awareness:** Uses worklist/BFS algorithm to avoid stack overflow, notes deduplication via staging area.

6. **Thread safety consideration:** Follows existing mutex pattern, notes that DescendentNotifierToReindex doesn't need its own mutex.

## Verdict

- [ ] APPROVED
- [x] APPROVED WITH MINOR REVISIONS
- [ ] NEEDS REVISION
- [ ] REJECTED

**Rationale:** The plan is fundamentally sound and demonstrates good understanding of the codebase. The identified issues are resolvable during implementation without major plan changes. The CRITICAL-2 issue is more of a documentation clarity issue than a technical blocker since the plan body has the correct location.

## Inline Adjustments for Implementation

1. **File changes table correction:** Remove `ThorgKernelBuilder.kt` from the file changes table - wiring happens in `Initializer.kt` only.

2. **Rename "DescendentNotifierToReindex" to "DescendantNotifierToReindex"** for spelling consistency.

3. **Add explicit note in Phase 3 Step 2:** "Insert call to `descendantNotifierToReindex.notifyDescendantsIfNeeded()` as the FIRST line in `processInternal()`, before `updateFileToNoteMap(events)`"
