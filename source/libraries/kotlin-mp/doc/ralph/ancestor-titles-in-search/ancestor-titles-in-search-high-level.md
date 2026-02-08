# Ancestor Titles in Search

## Problem Statement

Search currently only indexes individual note titles. Users cannot find notes by searching for ancestor titles (e.g., searching "Parent Title" won't find child notes whose ancestors have that title). This limits discoverability in hierarchical note structures.

## Goals

- Enable searching notes by their ancestor titles
- Automatically re-index descendants when a note's title changes
- Maintain search performance with appropriately scaled boost values

## Non-Goals (Out of Scope)

- Changing existing title search behavior
- Adding UI to display ancestor paths in search results
- Optimizing for extremely deep hierarchies (>20 levels)

## Solution Overview

Add two new search index fields (`TITLE_WITH_ANCESTORS`, `TITLE_WITH_ANCESTORS_EXACT`) that concatenate ancestor titles with the note's own title using `/` as separator. Implement `DescendentNotifierToReindex` to detect title changes and queue descendants for re-indexing via the existing staging area mechanism.

## User-Facing Behavior

- **Behavior: Search by ancestor title**
  - GIVEN a note hierarchy: `grandparent.parent.child` where grandparent has title "GP Title", parent has title "Parent Title", child has title "Child Title"
  - WHEN user searches for "GP Title"
  - THEN the child note appears in results (because its indexed `TITLE_WITH_ANCESTORS` contains "GP Title/Parent Title/Child Title")

- **Behavior: Ancestor title includes stub notes**
  - GIVEN a note `a.b.c` where `a` and `a.b` are stubs (derived titles: "a", "b")
  - WHEN the note is indexed
  - THEN `TITLE_WITH_ANCESTORS` contains "a/b/c's title"

- **Behavior: Re-index descendants on title change**
  - GIVEN a parent note with title "Old Title" and descendants
  - WHEN the parent note's title is changed to "New Title"
  - THEN all descendants are queued for re-indexing (via EventSystem -> staging area)

- **Behavior: Re-index descendants when stub becomes real**
  - GIVEN a stub note `parent` with descendant `parent.child`
  - WHEN a real note file is created at `parent.md` with title "Real Parent Title"
  - THEN `parent.child` is queued for re-indexing

- **Behavior: No re-index when title unchanged**
  - GIVEN a note is modified but title remains the same
  - WHEN the note is processed
  - THEN descendants are NOT queued for re-indexing

## Key Decisions

| Decision | Choice | Rationale |
|----------|--------|-----------|
| Ancestor title format | `GrandparentTitle/ParentTitle/NoteTitle` | Matches hierarchical path structure; `/` separator enables searching compound paths. Uses case-insensitive approach like existing title fields. |
| Stub handling | Use stub's derived title (note name segment) | Stubs already have `title` property returning last name segment. Allows working at Note interface abstraction level. |
| Re-index mechanism | Queue via `ManualFileChangesEventEmitter` | Doesn't block current indexing cycle; uses existing staging area via EventSystem. |
| Re-index timing | BEFORE other index updates | Need previous state from `pathToNoteMap` to detect title changes. |
| Boost scaling | `ANCESTOR_TITLE_BOOST_SCALE_FACTOR = 0.8` | Ancestor matches less specific than direct title matches. Named constant for clarity. |

## Key Types & Interfaces

| Type/Interface | Purpose | Location | Key Fields/Methods |
|----------------|---------|----------|-------------------|
| `DescendentNotifierToReindex` | Detects title changes and queues descendants | `thorgCore/.../index/fileChangeProcessor/` | `notifyDescendentsIfNeeded(events)` |

## Components / Architecture

1. **New methods on AbstractNote** (delegating to NoteNameIndex):
   - `ancestorsAndMe()`: Returns `List<Note>` from rootmost ancestor to self
   - `descendents()`: Returns `List<Note>` of all descendants (warning: can be expensive; excludes self)

2. **New NoteNameIndex methods**:
   - `ancestorsAndMe(note: Note)`: Walks up hierarchy, returns root-to-self list
   - `descendentsOf(note: Note)`: Recursively collects all descendants

3. **New index fields** in `IndexDocumentFieldName`:
   - `TITLE_WITH_ANCESTORS` (AnalyzerType.CONTENT) - splits on case changes
   - `TITLE_WITH_ANCESTORS_EXACT` (AnalyzerType.WHITESPACE_EXACT) - preserves compound terms

4. **SearchBoostConfig additions**:
   - `titleWithAncestorsBoost: Float = titleBoost * ANCESTOR_TITLE_BOOST_SCALE_FACTOR`
   - `titleWithAncestorsExactBoost: Float = titleExactBoost * ANCESTOR_TITLE_BOOST_SCALE_FACTOR`

5. **DescendentNotifierToReindex** (new class):
   - Injected into `FileChangeEventProcessorL0`
   - Has access to `pathToNoteMap` and `noteNameIndex`
   - Uses `ManualFileChangesEventEmitter` to queue re-index events via EventSystem

6. **Documentation**: `$THORG_VAULT/t.int.vsc.feature.ancestor-titles-in-search` with anchor points

## Success Criteria

- [x] Searching an ancestor's title returns descendant notes in results
- [x] Stub note titles (derived from note name) are included in ancestor path
- [x] Changing a note's title triggers re-indexing of all its descendants
- [x] Creating a real note where a stub existed triggers descendant re-indexing
- [x] Modifying a note without title change does NOT trigger descendant re-indexing
- [x] All new code has appropriate unit/integration tests
- [x] Documentation note created with anchor points to implementation

## Phases Overview

| Phase | Name | Summary |
|-------|------|---------|
| 01 | implementation | Add ancestor title fields, re-indexing logic, and documentation |

See individual task file(s) in `./tasks/done/` for details.

## Callouts

- **Spelling deviation**: Implementation uses "descendant" (with 'a') instead of spec's "descendent" (with 'e'). Both are valid, but "descendant" is more common in modern usage. This is acceptable.
- **Wiring location**: `DescendantNotifierToReindex` is wired in `Initializer.kt` (not `ThorgKernelBuilder.kt` as spec suggested) - this is the correct location based on codebase patterns.
- No blocking issues or questions for human arose during 01_implementation.md.

## Open Questions (if any)

None - requirements are fully specified.
