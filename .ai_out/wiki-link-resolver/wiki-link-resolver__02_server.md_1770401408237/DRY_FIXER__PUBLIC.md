# Phase 02: Server -- DRY Analysis and Fixes

## Status: ONE DRY VIOLATION FIXED

## Analysis Summary

Analyzed all 8 new files (6 production, 2 test) for knowledge duplication both within the new code and between new and existing code.

### Violations Found

#### 1. FakeNoteNameIndex duplicated 3 times -- FIXED

**Knowledge duplicated:** "How to stub the NoteNameIndex interface for unit tests" -- specifically the 7 no-op method implementations (`childrenOf` x2, `parentsOf`, `ancestorsAndMe`, `descendantsOf`, `size`, `updateIndexWithNotes`, `dumpDebugStateAsJson`).

**Why this is knowledge duplication:** If `NoteNameIndex` adds a new method, all 3 private copies must change together. They represent the same knowledge: "the default no-op behavior for a test fake of NoteNameIndex."

**Locations (before fix):**
- `thorgCore/src/jvmTest/.../WikiLinkResolverModelImplTest.kt` (this PR, ~30 lines)
- `thorgCore/src/jvmTest/.../NewNoteInSearchEligibilityCheckerTest.kt` (pre-existing, ~30 lines)
- `thorgCore/src/jvmTest/.../IsNoteEligibleForCreationLogicTest.kt` (pre-existing, ~45 lines)

**Fix applied:**
Extracted a shared `FakeNoteNameIndex` to `thorgCoreTestTools/src/jvmMain/.../testsetup/mocks/FakeNoteNameIndex.kt`. The shared class accepts a `notesForNameLookup` lambda (with a convenience `Map<String, List<Note>>` constructor), keeping test-specific note creation logic local to each test file while eliminating the 7 duplicated stub methods.

### Items Analyzed but NOT Violations

#### Domain types vs API DTOs
`WikiLinkResolvedNote` / `WikiLinkResolvedTransclusion` (domain) look similar to `WikiLinkResolvedNoteApiItem` / `WikiLinkResolvedTransclusionApiItem` (API DTOs). These represent **different knowledge**: the domain model contract vs the HTTP serialization contract. They can and should change independently (e.g., API versioning, adding API-only fields). NOT a DRY violation.

#### Mapping logic in WikiLinkResolverModelImpl
`getMetadataForWikiLink` and `getTransclusionContent` both call `resolveNotes` then `.map`. The shared lookup/filter is already extracted into `resolveNotes`. The mapping differs (metadata fields vs metadata + markdown content). NOT a DRY violation.

#### Controller endpoint methods
`getMetadata` and `getTransclusionContent` in `WikiLinkResolverController` follow the same structural pattern (`withRequestContext { ... }`) but call different model methods and map to different response types. This is incidental structural similarity, not knowledge duplication. NOT a DRY violation.

#### fakeIndexWithExistingNames helper in 2 test files
After extracting the shared `FakeNoteNameIndex`, both `NewNoteInSearchEligibilityCheckerTest` and `IsNoteEligibleForCreationLogicTest` have a small `fakeIndexWithExistingNames` helper (~8 lines). This wraps "create a FakeNoteNameIndex from a set of note names using NoteMocker." Per PARETO: at only 8 lines and 2 copies, this is not worth extracting to shared code. The main DRY win (eliminating ~30 lines of stub boilerplate x 3) is already achieved.

---

## Files Changed

| # | File | Change |
|---|------|--------|
| 1 | `thorgCoreTestTools/src/jvmMain/.../testsetup/mocks/FakeNoteNameIndex.kt` | **NEW** -- Shared test utility |
| 2 | `thorgCore/src/jvmTest/.../WikiLinkResolverModelImplTest.kt` | Removed private FakeNoteNameIndex, imported shared one |
| 3 | `thorgCore/src/jvmTest/.../NewNoteInSearchEligibilityCheckerTest.kt` | Removed private FakeNoteNameIndex, uses shared one via local helper |
| 4 | `thorgCore/src/jvmTest/.../IsNoteEligibleForCreationLogicTest.kt` | Removed private FakeNoteNameIndex, uses shared one via local helpers |

## Test Results

| Test | Result |
|------|--------|
| WikiLinkResolverModelImplTest (20 tests) | PASS |
| NewNoteInSearchEligibilityCheckerTest | PASS |
| IsNoteEligibleForCreationLogicTest | PASS |
| thorgServer compilation | PASS |
