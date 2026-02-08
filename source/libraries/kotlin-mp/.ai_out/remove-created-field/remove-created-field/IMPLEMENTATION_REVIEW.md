# Implementation Review: Remove `createdMillis` Field

## Status: NEEDS_ITERATION

## Summary

The implementation successfully removed `createdMillis` from most of the codebase following the 9-phase plan. However, 2 test expected files were missed, causing test failures.

## Verification Results

### Compilation
PASSED - No remaining references to `createdMillis`, `CREATED_MILLIS`, or `fmCreatedMillis` in Kotlin source files.

### Tests
FAILED - 2 tests failing in `NoteFileWriterImplTest`:
- `should write the expected note to the file`
- `should update the note content and write the modified note to the file`

### Grep Verification
Searched for:
- `createdMillis` in `*.kt` files: No matches
- `CREATED_MILLIS` in `*.kt` files: No matches
- `fmCreatedMillis` in `*.kt` files: No matches

All remaining matches are in `.ai_out/` documentation files (expected).

### Documentation
- `t.ext.data.type.note.frontmatter.field.created.md` deleted from thorg-vault: CONFIRMED
- `t.ext.data.type.note.frontmatter.field.md` no longer references `created` as a field: CONFIRMED

## IMPORTANT Issue - Must Fix

### Missed Test Expected Files

**Files requiring update:**
1. `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmTest/resources/NoteWriterImplTest/expected-note-to-write.md`
2. `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmTest/resources/NoteWriterImplTest/expected-note-to-write-modified.md`

**Issue:** Both files still contain `created: 5555555555` on line 5. The `NoteTestUtil.createSingleTestNote()` was correctly updated to NOT include `created` in the frontMatterMap, but the expected output files were not updated to match.

**Fix required:** Remove line 5 (`created: 5555555555`) from both expected files.

### Current content of `expected-note-to-write.md`:
```markdown
---
title: Note
id: 12345678
updated: 6666666666
created: 5555555555      <-- REMOVE THIS LINE
---

# Note
...
```

### Expected content after fix:
```markdown
---
title: Note
id: 12345678
updated: 6666666666
---

# Note
...
```

## Suggestions

### Other test files with `created:` field (NO ACTION NEEDED)

There are many other test files in `/thorgCore/src/jvmTest/resources/` containing `created:` in their YAML frontmatter. These are:
- Input files for tests that read existing notes
- Expected files for conflict resolution tests

These do NOT need to be updated because:
1. The implementation correctly handles backward compatibility - notes with existing `created` field still parse
2. These tests are passing (only 2 tests failed, both in `NoteFileWriterImplTest`)
3. These represent "real world" existing notes that may have the `created` field

The only files that needed updating were those that compare **generated output** against expected files, where the generation logic was changed.

## Completeness Assessment

| Area | Status |
|------|--------|
| Note interface | Complete |
| NoteImpl/FakeNote/StubNoteImpl | Complete |
| AbstractNote | Complete |
| ShallowParsedData | Complete |
| NoteShallowParserL1 | Complete |
| NewNoteFactoryImpl | Complete |
| VaultInternalAPIImpl | Complete |
| IndexDocumentFieldName | Complete |
| IndexDocumentFactory | Complete |
| SearchBoostConfig | Complete |
| SearchBoostConfigExtensions | Complete |
| UnresolvedPendingVisitEventProcessorImpl | Complete |
| ConcernAnalyzer | Complete |
| ValType | Complete |
| NoteTestUtil | Complete |
| TestShallowParsedDataFactory | Complete |
| FileTestExtensions | Complete |
| LinkedTestNote | Complete |
| Test files (deleted) | Complete |
| Documentation | Complete |
| **Expected test files** | **INCOMPLETE** |

## Action Required

Update the following 2 files to remove the `created` line:

1. `thorgCore/src/jvmTest/resources/NoteWriterImplTest/expected-note-to-write.md`
   - Remove line 5: `created: 5555555555`

2. `thorgCore/src/jvmTest/resources/NoteWriterImplTest/expected-note-to-write-modified.md`
   - Remove line 5: `created: 5555555555`

After these fixes, re-run: `./gradlew thorgCore:jvmTest`
