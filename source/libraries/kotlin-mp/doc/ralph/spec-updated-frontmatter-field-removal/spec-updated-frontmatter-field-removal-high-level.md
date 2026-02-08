# Remove Frontmatter Updated Field

## Problem Statement
The frontmatter `updated` field creates merge conflicts and maintenance overhead. We're switching to rely solely on OS filesystem modification time (`osUpdatedMillis`) for tracking when notes were last updated.

## Goals
- Change `Note.updatedMillis()` to return OS filesystem modification time instead of frontmatter value
- Remove `fmUpdatedMillis` field from `ShallowParsedData`
- Stop extracting/requiring `updated` from frontmatter during parsing
- Stop writing `updated` to new notes' frontmatter
- Clean up related dead code, tests, and documentation

## Non-Goals (Out of Scope)
- Removing `created` field (already done separately)
- Consolidating `updatedMillis()` and `osUpdatedMillis()` interface methods
- Modifying merge conflict resolution logic (`NoteFrontMatterMerger`)
- Actively stripping `updated` from existing notes

## Solution Overview
Change `NoteImpl.updatedMillis()` to return `shallowParsed.osUpdatedMillis`, remove the `fmUpdatedMillis` field from `ShallowParsedData`, and clean up all code that extracts, writes, or depends on the frontmatter `updated` field. Existing notes with `updated` in frontmatter will continue to parse successfully (field is ignored but preserved).

## User-Facing Behavior

- **Behavior: Note timestamp reflects OS time**
  - GIVEN a note exists on disk
  - WHEN `note.updatedMillis()` is called
  - THEN returns the OS filesystem modification time (mtime)

- **Behavior: New notes have no `updated` in frontmatter**
  - GIVEN a user creates a new note
  - WHEN the note is written to disk
  - THEN frontmatter does NOT contain `updated` field

- **Behavior: Existing `updated` field is preserved**
  - GIVEN a note has `updated: 1234567890` in frontmatter
  - WHEN the note content is edited and saved
  - THEN the `updated` field remains unchanged in frontmatter

- **Behavior: Missing `updated` is not an error**
  - GIVEN a note has no `updated` field in frontmatter
  - WHEN the note is parsed
  - THEN parsing succeeds without error

## Key Decisions
| Decision | Choice | Rationale |
|----------|--------|-----------|
| Existing notes with `updated` | Silently ignore, don't touch | Backward compatible, no unnecessary file churn |
| Interface methods | Keep `updatedMillis()` and `osUpdatedMillis()` separate | Minimal interface change for now |
| Search index field name | Keep `UPDATED_MILLIS` | No need to rename, just different source |
| `FrontMatterUpdatedFieldLogic.kt` | Delete entirely | Dead code (feature already disabled) |
| `copyWithUpdated()` | Delete | No longer needed |
| Constants `UPDATED`/`FieldKey.UPDATED` | Remove | No longer needed |
| `NoteImplCompactJson.updated` | Remove from JSON output | Clean removal |
| `NoteFrontMatterMerger` | Keep as-is | Gracefully handles existing notes with `updated` during merges |
| Merge conflict test data | Keep as-is | Tests real-world scenarios |

## Components / Architecture

**Core Data Model:**
- `ShallowParsedData` - Remove `fmUpdatedMillis` field
- `NoteImpl` - Change `updatedMillis()` to use `osUpdatedMillis`

**Parsing:**
- `NoteShallowParserL1` - Stop extracting `updated` from frontmatter

**Note Creation:**
- `NewNoteFactoryImpl` - Stop writing `updated` to new notes

**Cleanup:**
- `FrontMatterUpdatedFieldLogic` - Delete entirely
- `ShallowParsedData.copyWithUpdated()` - Delete
- `Constants.FrontMatter.UPDATED` / `FieldKey.UPDATED` - Remove
- `NoteImplCompactJson` - Remove `updated` field

**Tests:**
- Update/remove tests that depend on `fmUpdatedMillis`
- Add test verifying existing `updated` field is preserved on edit

**Documentation (thorg-vault):**
- Modify `t.ext.data.type.note.updated.md` - Clarify OS mtime usage, add transclusion
- Create `t.ext.tip.git.restore-modification-time-mtime.md` - Explain git-restore-mtime tool
- Update `t.ext.command.search.quick.updated-since.md` - Add transclusion
- Update `t.ext.command.search.quick.in-subtree.updated-since.md` - Add transclusion
- Update `t.ext.data.type.note.frontmatter.field.md` - Remove `updated` from required fields
- Delete `t.ext.data.type.note.frontmatter.field.updated.md`

## Success Criteria
- [x] `NoteImpl.updatedMillis()` returns `shallowParsed.osUpdatedMillis`
- [x] `fmUpdatedMillis` field removed from `ShallowParsedData`
- [x] Parser does not extract/require `updated` field
- [x] New notes created without `updated` in frontmatter
- [x] Existing notes with `updated` parse successfully (field ignored)
- [x] Test verifies editing a note with `updated` field leaves it untouched
- [x] `FrontMatterUpdatedFieldLogic.kt` deleted
- [x] `copyWithUpdated()` deleted
- [x] Constants removed
- [x] `NoteImplCompactJson` no longer includes `updated`
- [x] All existing tests pass (with appropriate updates)
- [x] Documentation updated per requirements
- [x] Build succeeds: `./gradlew buildLibs`

## Phases Overview
| Phase | Name | Summary | Status |
|-------|------|---------|--------|
| 01 | implementation | Remove fmUpdatedMillis, update code, tests, and documentation | DONE |

See completed task in `./tasks/done/` for details.

## Open Questions
None - all requirements clarified.
