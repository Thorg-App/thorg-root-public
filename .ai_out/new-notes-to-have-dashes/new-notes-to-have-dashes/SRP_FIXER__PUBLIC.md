# SRP Analysis: New Notes to Have Dashes

## Verdict: NO SRP violations found. No changes needed.

## Analysis

### 1. `NoteNameUtil.searchStringToNoteName()` -- Correctly placed

`NoteNameUtil` owns a single cohesive responsibility: **note name conventions** (how note names are structured, parsed, and transformed).

All its methods serve this one axis of change:

| Method | Purpose |
|--------|---------|
| `generateParentNoteName()` | Hierarchical structure extraction |
| `extractLastPartOfNoteName()` | Hierarchical structure extraction |
| `extractDefaultTitle()` | Note name to display title (dashes to spaces) |
| `searchStringToNoteName()` | Search string to note name (spaces to dashes) |
| `formatChildName()` | Child note name formatting |

`searchStringToNoteName()` is the **logical inverse** of `extractDefaultTitle()`. Both use the same two constants (`NOTE_NAME_WORD_SEPARATOR` and `TITLE_WORD_SEPARATOR`). If the naming convention changes (e.g., underscores instead of dashes), both methods change together -- confirming they belong in the same module.

This is a single responsibility (note name conventions) with multiple callers -- not multiple responsibilities.

### 2. `NewNoteInSearchEligibilityChecker` -- Clean delegation, single responsibility maintained

This class bridges the search domain to the note creation eligibility domain. It has ONE reason to change: if the bridging between search requests and note creation eligibility changes.

It correctly delegates:
- **Name convention logic** to `NoteNameUtil` (does not own conversion rules itself)
- **Eligibility logic** to `IsNoteEligibleForCreationLogic` (does not own business rules itself)

The change from inline conversion to `NoteNameUtil.searchStringToNoteName()` actually **improves** SRP by ensuring the name convention logic is not scattered across classes.

## Change Together Test

- If note naming conventions change: only `NoteNameUtil` changes. PASS.
- If search-to-creation bridging changes: only `NewNoteInSearchEligibilityChecker` changes. PASS.
- If eligibility rules change: only `IsNoteEligibleForCreationLogic` changes. PASS.

No mixed responsibilities. No scattered responsibilities. Each module has a clear, single axis of change.
