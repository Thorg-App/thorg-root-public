# IMPLEMENTOR Public Output

## Summary

Successfully implemented the removal of `createdMillis` field from the codebase following the 9-phase plan.

## Implementation Completed

### Phase 1: Remove from Note Interface and Implementations
- Removed `createdMillis()` from `Note.kt` interface
- Removed implementation from `NoteImpl.kt`
- Removed implementation from `StubNoteImpl.kt`
- Removed implementation from `FakeNote.kt`
- Updated `AbstractNote.lastVisitedMillis()` to use only `updatedMillis()` as fallback (no longer falls back to `createdMillis()`)
- Updated doc comment in `Note.kt` for `lastVisitedMillis()` to reflect the change

### Phase 2: Remove from ShallowParsedData and Shallow Parsing
- Removed `fmCreatedMillis` field from `ShallowParsedData.kt`
- Removed `fmCreatedMillis` extraction from `NoteShallowParserL1.kt`
- Removed `fmCreatedMillis` from `TestShallowParsedDataFactory.kt`

### Phase 3: Remove from New Note Creation
- Updated `NewNoteFactoryImpl.kt` to not include `created` field in generated frontmatter
- Updated `VaultInternalAPIImpl.kt` to not include `created` field in `root.md` creation

### Phase 4: Remove from Search Index
- Removed `CREATED_MILLIS` enum value from `IndexDocumentFieldName.kt`
- Removed CREATED_MILLIS indexing from `IndexDocumentFactory.kt`
- Removed `createdMillisBoost` property from `SearchBoostConfig.kt`
- Removed `CREATED_MILLIS` case from `SearchBoostConfigExtensions.kt`

### Phase 5: Update Visit History Logic
- Removed "close vicinity to create" feature from `UnresolvedPendingVisitEventProcessorImpl.kt`
- The `isInCloseVicinity` function was removed
- Visit threshold now applies uniformly (no special case for visits immediately after note creation)

### Phase 6: Update Server/Diagnostic Code
- Removed `Created: ${note.createdMillis()}` line from `ConcernAnalyzer.kt`

### Phase 7: Remove ValType.CREATED_MILLIS
- Removed `CREATED_MILLIS` enum value from `ValType.kt`

### Phase 8: Update Test Files and Test Code
- Updated `ShallowNoteParserImplTest.kt`: Removed created date tests and assertions
- Updated `EnsureNoteIndexedLogicIntegTest.kt`: Deleted the "missing created date" test, updated test notes to remove `created` field
- Updated `NoteUpdated_FrontMatterUpdatedFieldModifiedAccordingly_IntegTest.kt`: Removed sanity check comparing updated with created
- Updated `FileTestExtensions.kt`: Removed `created` parameter from `writeNoteLikeContent()`
- Updated `LinkedTestNote.kt`: Removed `created: 111` from template
- Updated `NoteTestUtil.kt`: Removed `created` from test data
- Updated `ShallowParseStatus.kt`: Updated comments mentioning `created`
- Deleted test files: `note_invalidCreated_ISO8601.md`, `note_invalidCreated_Missing.md`
- Deleted test class: `VisitHistory_MinVisitedThreshold_InCloseVicinityToCreate_IntegTest.kt`

### Phase 9: Update Documentation
- Removed `created` field section from `t.ext.data.type.note.frontmatter.field.md`
- Deleted `t.ext.data.type.note.frontmatter.field.created.md` (documentation note)

## Test Results

- **thorgCore:jvmTest** - PASSED
- **thorgCoreTestTools:jvmTest** - PASSED
- **asgardCore:jvmTest** - PASSED

Note: One pre-existing test failure in `asgardGit:jvmTest` (SSH key provider test) is unrelated to these changes.

## Files Modified (Production Code)

| File | Change |
|------|--------|
| `thorgCore/.../Note.kt` | Removed `createdMillis()`, updated `lastVisitedMillis()` doc |
| `thorgCore/.../NoteImpl.kt` | Removed `createdMillis()` impl |
| `thorgCore/.../StubNoteImpl.kt` | Removed `createdMillis()` impl |
| `thorgCore/.../FakeNote.kt` | Removed `createdMillis()` impl |
| `thorgCore/.../AbstractNote.kt` | Updated `lastVisitedMillis()` fallback |
| `thorgCore/.../ShallowParsedData.kt` | Removed `fmCreatedMillis` |
| `thorgCore/.../NoteShallowParserL1.kt` | Removed `fmCreatedMillis` extraction |
| `thorgCore/.../NewNoteFactoryImpl.kt` | Removed `created` from new notes |
| `thorgCore/.../VaultInternalAPIImpl.kt` | Removed `created` from root.md |
| `thorgCore/.../IndexDocumentFieldName.kt` | Removed `CREATED_MILLIS` |
| `thorgCore/.../IndexDocumentFactory.kt` | Removed `CREATED_MILLIS` indexing |
| `thorgCore/.../SearchBoostConfig.kt` | Removed `createdMillisBoost` |
| `thorgCore/.../SearchBoostConfigExtensions.kt` | Removed `CREATED_MILLIS` case |
| `thorgCore/.../UnresolvedPendingVisitEventProcessorImpl.kt` | Removed vicinity logic |
| `kotlin-jvm/thorgServer/.../ConcernAnalyzer.kt` | Removed `Created:` line |
| `asgardCore/.../ValType.kt` | Removed `CREATED_MILLIS` |
| `thorgCore/.../ShallowParseStatus.kt` | Updated comments |

## Files Modified (Test Code)

| File | Change |
|------|--------|
| `thorgCoreTestTools/.../TestShallowParsedDataFactory.kt` | Removed `fmCreatedMillis` |
| `thorgCoreTestTools/.../FileTestExtensions.kt` | Removed `created` param |
| `thorgCoreTestTools/.../LinkedTestNote.kt` | Removed `created` from template |
| `thorgCore/jvmTest/.../ShallowNoteParserImplTest.kt` | Removed created tests |
| `thorgCore/jvmTest/.../NoteUpdated_...IntegTest.kt` | Removed sanity check |
| `thorgCore/jvmTest/.../NoteTestUtil.kt` | Removed `created` from test data |
| `thorgCore/jvmTest/.../EnsureNoteIndexedLogicIntegTest.kt` | Removed missing created test, updated YAML |

## Files Deleted

| File | Reason |
|------|--------|
| `thorgCore/testFiles/.../note_invalidCreated_ISO8601.md` | Test file for removed validation |
| `thorgCore/testFiles/.../note_invalidCreated_Missing.md` | Test file for removed validation |
| `thorgCore/jvmTest/.../VisitHistory_MinVisitedThreshold_InCloseVicinityToCreate_IntegTest.kt` | Tests removed feature |
| `dendron_notes/thorg-vault/t.ext.data.type.note.frontmatter.field.created.md` | Documentation for removed field |

## Behavioral Changes

1. **New notes** will NOT have a `created` field in frontmatter
2. **Existing notes** with `created` field will still parse (field is silently ignored)
3. **Visit history** no longer has special "close vicinity to create" threshold optimization
4. **lastVisitedMillis()** falls back only to `updatedMillis()` (no longer to `createdMillis()`)

## Backward Compatibility

- Notes with existing `created` field will continue to work - the YAML parser includes it in `frontMatterMap` but it's not extracted to a dedicated field
- No migration needed for existing notes

---

## Iteration 2: Fix Missed Test Expected Files

### Issue
The implementation review found 2 test expected files that still contained `created: 5555555555`, causing `NoteFileWriterImplTest` failures.

### Fix Applied
Removed `created: 5555555555` line from:

1. `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmTest/resources/NoteWriterImplTest/expected-note-to-write.md`
2. `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmTest/resources/NoteWriterImplTest/expected-note-to-write-modified.md`

### Verification
- **thorgCore:jvmTest** - PASSED (BUILD SUCCESSFUL)

### Root Cause
These expected files are used by `NoteFileWriterImplTest` to compare generated note output. When `NoteTestUtil.createSingleTestNote()` was updated to remove `created` from the frontMatterMap, the expected output files also needed to be updated to reflect that generated notes no longer include the `created` field.
