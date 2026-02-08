# Implementation Plan: Remove `createdMillis` Field

## Problem Understanding

**Goal**: Completely remove the `created` frontmatter field and its associated `createdMillis()` function from the codebase.

**Key Constraints**:
- Must leverage compile-time checking (when expression exhaustiveness) to ensure all usages are found
- Must update documentation
- Must maintain backward compatibility for existing notes (they can keep `created` field, but it will be ignored)
- Must update tests appropriately

**Assumptions**:
- Existing notes with `created` field will continue to work (field ignored during parsing)
- New notes will NOT have `created` field in frontmatter
- No migration/removal of `created` from existing notes is required

## High-Level Architecture

The `created` field flows through several layers:

```
Frontmatter YAML (file)
    -> NoteShallowParserL1 (extracts to fmCreatedMillis)
    -> ShallowParsedData (stores fmCreatedMillis)
    -> NoteImpl (exposes via createdMillis())
    -> Note interface (defines createdMillis())
    -> Index (stores CREATED_MILLIS field)
    -> Search boost config (createdMillisBoost)
    -> Visit history (uses for "close vicinity" logic)
    -> ConcernAnalyzer (logging)
```

## Implementation Phases

### Phase 1: Remove from Note Interface and Implementations

**Goal**: Remove `createdMillis()` from the Note interface, triggering compile errors in all implementations.

**Components Affected**:
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/Note.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/impl/NoteImpl.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/impl/StubNoteImpl.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/FakeNote.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/AbstractNote.kt` (uses `createdMillis()` as fallback in `lastVisitedMillis()`)

**Key Steps**:
1. Remove `suspend fun createdMillis(): Long` from `Note.kt` interface (lines 147-148)
2. Remove implementation from `NoteImpl.kt` (line 90)
3. Remove implementation from `StubNoteImpl.kt` (line 108)
4. Remove implementation from `FakeNote.kt` (line 78)
5. Update `AbstractNote.lastVisitedMillis()` to use only `updatedMillis()` as fallback (line 43)

**Dependencies**: None

**Verification**: Compile `thorgCore` module - expect failures in places using `createdMillis()`

---

### Phase 2: Remove from ShallowParsedData and Shallow Parsing

**Goal**: Remove `fmCreatedMillis` from the data structure and parsing logic.

**Components Affected**:
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/markdown/shallowParse/data/ShallowParsedData.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/markdown/shallowParse/NoteShallowParserL1.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCoreTestTools/src/commonMain/kotlin/com/thorg/testsetup/TestShallowParsedDataFactory.kt`

**Key Steps**:
1. Remove `val fmCreatedMillis: Long` from `ShallowParsedData.kt` (lines 49-53)
2. Remove `fmCreatedMillis = extractDate("created", ...)` from `NoteShallowParserL1.kt` (line 81)
3. Remove `fmCreatedMillis = 0` from `TestShallowParsedDataFactory.kt` (line 19)

**Dependencies**: Phase 1 must complete first (to avoid compile errors from NoteImpl accessing fmCreatedMillis)

**Verification**: Compile - ShallowParsedData usages will fail if they still reference fmCreatedMillis

---

### Phase 3: Remove from New Note Creation

**Goal**: Stop writing `created` field when creating new notes.

**Components Affected**:
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/mutate/newNote/impl/NewNoteFactoryImpl.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/kernel/impl/internalApi/VaultInternalAPIImpl.kt` (createRootMd)

**Key Steps**:
1. In `NewNoteFactoryImpl.generateFrontMatter()`: Remove `createdMillis = currentTime` parameter (line 101)
2. In `NewNoteFactoryImpl.generateFrontMatterFromFormattedMetadata()`: Remove `createdMillis` parameter and the line adding it to frontMatterMap (lines 163, 171)
3. In `NewNoteFactoryImpl.createNewNoteFromFormattedDataWithoutFileWrite()`: Remove the line reading `fmCreatedMillis` (line 125)
4. In `VaultInternalAPIImpl.createRootMd()`: Remove the line adding "created" to frontMatterMap (line 186)

**Dependencies**: Phase 2 must complete first

**Verification**: Create a new note and verify frontmatter does NOT contain `created` field

---

### Phase 4: Remove from Search Index

**Goal**: Stop indexing `created` field in Lucene.

**Components Affected**:
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/data/IndexDocumentFieldName.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/IndexDocumentFactory.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/orchestration/config/SearchBoostConfig.kt`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/index/searchIndex/impl/queryExecutor/SearchBoostConfigExtensions.kt`

**Key Steps**:
1. Remove `CREATED_MILLIS` enum value from `IndexDocumentFieldName.kt` (line 86)
2. Remove line adding CREATED_MILLIS to doc from `IndexDocumentFactory.kt` (line 63)
3. Remove `createdMillisBoost` property from `SearchBoostConfig.kt` (line 30)
4. Remove the `CREATED_MILLIS -> createdMillisBoost` case from `SearchBoostConfigExtensions.kt` (line 26) - Kotlin compiler will catch this due to exhaustive when

**Dependencies**: Phase 1 must complete first

**Verification**: Compile - enum when expressions will fail if CREATED_MILLIS case not removed

---

### Phase 5: Update Visit History Logic

**Goal**: Remove usage of `createdMillis()` in visit history processing.

**Components Affected**:
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/visitHistory/impl/processing/unresolved/impl/UnresolvedPendingVisitEventProcessorImpl.kt`

**Key Steps**:
1. In `enqueueVisitEventInternal()` (lines 260-289): Remove the "close vicinity to create" logic that uses `createdMillis()`. This feature provided reduced threshold for visits happening immediately after note creation.

**Design Decision**: The "close vicinity to create" feature can be:
- Option A: **Remove entirely** - simplest approach, visit threshold applies uniformly
- Option B: Use `updatedMillis()` as proxy (both are same at creation time)

**Recommendation**: Option A (remove entirely) - the feature was a minor optimization and adds complexity. If needed later, can be re-implemented differently.

**Dependencies**: Phase 1 must complete first

**Verification**: Run visit history tests

---

### Phase 6: Update Server/Diagnostic Code

**Goal**: Remove usage in diagnostic/dev code.

**Components Affected**:
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/kotlin-jvm/thorgServer/src/main/kotlin/com/thorg/server/controller/dev/impl/ConcernAnalyzer.kt`

**Key Steps**:
1. Remove `Created: ${note.createdMillis()}` line from diagnostic output (line 88)

**Dependencies**: Phase 1 must complete first

**Verification**: Compile

---

### Phase 7: Remove ValType.CREATED_MILLIS

**Goal**: Remove the value type used for logging.

**Components Affected**:
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/data/value/ValType.kt`

**Key Steps**:
1. Remove `CREATED_MILLIS(UserSpecificity.USER_AGNOSTIC, Any::class)` enum value (line 225)

**Dependencies**: Phase 5 must complete first (that's the only usage)

**Verification**: Compile

---

### Phase 8: Update Test Files and Test Code

**Goal**: Update all tests that reference `created` field or `createdMillis()`.

**Components Affected**:
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/shallowParse/impl/ShallowNoteParserImplTest.kt` (remove created date tests, lines 44-48, 244-264)
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/kernel/noteLifeCycle/update/NoteUpdated_FrontMatterUpdatedFieldModifiedAccordingly_IntegTest.kt` (remove sanity check at line 42-44)
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/index/NoteTestUtil.kt` (remove `created` from test data)
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/index/EnsureNoteIndexedLogicIntegTest.kt` (DELETE test "SHOULD throw NoteCouldNotBeIndexedException for note with missing created date", lines 143-165 - notes without `created` are now VALID)
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCoreTestTools/src/jvmMain/kotlin/com/thorg/core/testutil/extensions/FileTestExtensions.kt` (remove `created` parameter)
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCoreTestTools/src/commonMain/kotlin/com/thorg/testsetup/linkIndex/LinkedTestNote.kt` (remove `created: 111` from template)
- Test files in `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/testFiles/basicNoteParsing/`:
  - Remove `note_invalidCreated_ISO8601.md`
  - Remove `note_invalidCreated_Missing.md`
  - Update other test files to NOT require `created` field
- Multiple inline test data strings containing `created:` throughout the test suite
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/visitHistory/integ/visitHistoryService/minVisitThreshold/VisitHistory_MinVisitedThreshold_InCloseVicinityToCreate_IntegTest.kt` (DELETE or substantially modify - tests removed "close vicinity" feature)
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmMain/kotlin/com/thorg/core/markdown/shallowParse/data/ShallowParseStatus.kt` (update comments mentioning `created` as required field)

**Key Steps**:
1. Delete test files for created validation
2. Update test helper classes to not include/require `created`
3. Remove tests that specifically test `createdMillis()` behavior
4. Update inline test data strings (search for `created:` in test files)

**Dependencies**: Phases 1-7 must complete first

**Verification**: Run full test suite

---

### Phase 9: Update Documentation

**Goal**: Remove documentation about `created` field.

**Components Affected**:
- `/usr/local/workplace/mirror/thorg-root-mirror-1/dendron_notes/thorg-vault/t.ext.data.type.note.frontmatter.field.created.md` (delete or mark as deprecated)
- `/usr/local/workplace/mirror/thorg-root-mirror-1/dendron_notes/thorg-vault/t.ext.data.type.note.frontmatter.field.md` (remove created from list)

**Key Steps**:
1. Delete `t.ext.data.type.note.frontmatter.field.created.md`
2. Remove the `<details>` block for `created` from `t.ext.data.type.note.frontmatter.field.md` (lines 29-33)

**Dependencies**: None (can be done anytime)

**Verification**: Visual inspection

---

## Technical Considerations

### Backward Compatibility
- Notes with existing `created` field will still parse successfully - the YAML parser will include it in `frontMatterMap` but it won't be extracted to a dedicated field
- No migration needed for existing notes

### Index Rebuild
- After removing CREATED_MILLIS from index, a full re-index is NOT required for functionality
- Existing indexed documents with this field will simply have an unused field
- New documents won't include it

### Visit History Behavior Change
- The "close vicinity to create" optimization will be removed
- This is a minor behavioral change: visits immediately after note creation will use normal threshold instead of 0
- Impact is minimal - most users won't notice

## Testing Strategy

### Key Scenarios to Test
1. Creating new note - verify frontmatter has no `created` field
2. Opening existing note WITH `created` field - verify it still parses
3. Opening existing note WITHOUT `created` field - verify it still parses
4. Search/lookup - verify notes are still findable
5. Visit history - verify visits are still recorded

### Integration Points Requiring Tests
- New note creation flow
- Note parsing (with and without `created`)
- Search indexing

### Edge Cases
- Root.md creation during vault registration
- Notes with only `created` (no `updated`) - should fail on missing `updated`, not missing `created`

## Open Questions / Decisions Needed

1. **Visit History "Close Vicinity" Feature**: Should we completely remove this optimization, or substitute `updatedMillis()`?
   - **Recommendation**: Remove entirely (simplest, lowest risk)

2. **Documentation Note Deletion vs Deprecation**: Should we delete the created field documentation note or mark it as deprecated?
   - **Recommendation**: Delete it - keeping deprecated docs adds confusion

3. **Test Data Cleanup**: Many test files have `created:` in inline YAML strings. Should we update them all or leave them (they'll be ignored)?
   - **Recommendation**: Update them to remove `created:` - keeps test data clean and consistent with new behavior

## Files Summary

### Files to Modify (Production Code)
| File | Change |
|------|--------|
| `thorgCore/.../Note.kt` | Remove `createdMillis()` |
| `thorgCore/.../NoteImpl.kt` | Remove `createdMillis()` impl |
| `thorgCore/.../StubNoteImpl.kt` | Remove `createdMillis()` impl |
| `thorgCore/.../FakeNote.kt` | Remove `createdMillis()` impl |
| `thorgCore/.../AbstractNote.kt` | Update `lastVisitedMillis()` fallback |
| `thorgCore/.../ShallowParsedData.kt` | Remove `fmCreatedMillis` |
| `thorgCore/.../NoteShallowParserL1.kt` | Remove `fmCreatedMillis` extraction |
| `thorgCore/.../NewNoteFactoryImpl.kt` | Remove `created` from new notes |
| `thorgCore/.../VaultInternalAPIImpl.kt` | Remove `created` from root.md |
| `thorgCore/.../IndexDocumentFieldName.kt` | Remove `CREATED_MILLIS` |
| `thorgCore/.../IndexDocumentFactory.kt` | Remove `CREATED_MILLIS` indexing |
| `thorgCore/.../SearchBoostConfig.kt` | Remove `createdMillisBoost` |
| `thorgCore/.../SearchBoostConfigExtensions.kt` | Remove `CREATED_MILLIS` case |
| `thorgCore/.../UnresolvedPendingVisitEventProcessorImpl.kt` | Remove vicinity logic |
| `kotlin-jvm/thorgServer/.../ConcernAnalyzer.kt` | Remove `Created:` line |
| `asgardCore/.../ValType.kt` | Remove `CREATED_MILLIS` |

### Files to Modify (Test Code)
| File | Change |
|------|--------|
| `thorgCoreTestTools/.../TestShallowParsedDataFactory.kt` | Remove `fmCreatedMillis` |
| `thorgCoreTestTools/.../FileTestExtensions.kt` | Remove `created` param |
| `thorgCoreTestTools/.../LinkedTestNote.kt` | Remove `created` from template |
| `thorgCore/src/jvmTest/.../ShallowNoteParserImplTest.kt` | Remove created tests |
| `thorgCore/src/jvmTest/.../NoteUpdated_...IntegTest.kt` | Remove sanity check |
| `thorgCore/src/jvmTest/.../NoteTestUtil.kt` | Remove `created` from test data |
| `thorgCore/src/jvmTest/.../EnsureNoteIndexedLogicIntegTest.kt` | Remove missing created test |
| Multiple other test files | Update inline YAML strings |

### Files to Delete
| File | Reason |
|------|--------|
| `thorgCore/testFiles/.../note_invalidCreated_ISO8601.md` | Test file for removed validation |
| `thorgCore/testFiles/.../note_invalidCreated_Missing.md` | Test file for removed validation |
| `dendron_notes/thorg-vault/t.ext.data.type.note.frontmatter.field.created.md` | Documentation for removed field |

### Files to Update (Test Data)
| File | Change |
|------|--------|
| `thorgCore/testFiles/basicNoteParsing/validNote.md` | Optional: remove `created:` line |
| `thorgCore/testFiles/basicNoteParsing/h1.H2.h3.md` | Optional: remove `created:` line |
| Other test files | Remove `created:` from YAML frontmatter |

## Acceptance Criteria

1. **Compilation**: Project compiles without errors
2. **Tests**: All tests pass
3. **New Note Creation**: New notes do NOT have `created` field in frontmatter
4. **Existing Notes**: Notes with `created` field still parse and work correctly
5. **Search**: Notes are still searchable (no CREATED_MILLIS in index)
6. **Documentation**: No references to `created` field in user-facing docs
