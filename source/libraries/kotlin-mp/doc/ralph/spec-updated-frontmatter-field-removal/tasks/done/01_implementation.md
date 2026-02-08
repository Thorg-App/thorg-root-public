# Phase 01: Remove Frontmatter Updated Field

## Objective
Remove the frontmatter `updated` field from the codebase, switching `Note.updatedMillis()` to use OS filesystem modification time instead.

## Prerequisites
- None (first phase)

## Scope

### In Scope
- Change `NoteImpl.updatedMillis()` to return `osUpdatedMillis`
- Remove `fmUpdatedMillis` field from `ShallowParsedData`
- Stop extracting `updated` from frontmatter in parser
- Stop writing `updated` to new notes
- Delete dead code (`FrontMatterUpdatedFieldLogic`, `copyWithUpdated()`, constants)
- Update/remove affected tests
- Add test for preserving existing `updated` field
- Update documentation in thorg-vault

### Out of Scope
- Modifying `NoteFrontMatterMerger` (keep as-is)
- Modifying merge conflict test data (keep as-is)
- Consolidating interface methods

## Implementation Guidance

### Code Changes (in order)

**1. Core Data Model (`thorgCore/src/jvmMain/kotlin/com/thorg/core/markdown/shallowParse/data/ShallowParsedData.kt`):**
- Remove `fmUpdatedMillis: Long` field from data class
- Delete `ShallowParsedDataUtil.copyWithUpdated()` function

**2. Note Implementation (`thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/impl/NoteImpl.kt`):**
- Line 89: Change `override suspend fun updatedMillis(): Long = shallowParsed.fmUpdatedMillis` to use `shallowParsed.osUpdatedMillis`
- Remove `updated` field from `NoteImplCompactJson` serialization (around line 98)

**3. Parser (`thorgCore/src/jvmMain/kotlin/com/thorg/core/markdown/shallowParse/NoteShallowParserL1.kt`):**
- Remove `fmUpdatedMillis = extractDate("updated", file, frontMatter)` from `shallowParse()` method
- Note: Keep `extractDate()` method if used elsewhere, or delete if only used for `updated`

**4. New Note Creation (`thorgCore/src/jvmMain/kotlin/com/thorg/core/mutate/newNote/impl/NewNoteFactoryImpl.kt`):**
- Stop writing `updated` to new notes' frontmatter
- Remove `updatedMillis` parameter from `generateFrontMatterFromFormattedMetadata()` if no longer needed

**5. Delete Dead Code:**
- Delete `FrontMatterUpdatedFieldLogic.kt` entirely (`thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/`)
- Remove `Constants.FrontMatter.UPDATED` if it exists
- Remove `FrontMatter.FieldKey.UPDATED` constant

**6. Test Updates:**

*Delete entirely:*
- `NoteUpdated_FrontMatterUpdatedFieldModifiedAccordingly_IntegTest.kt` (tests disabled feature)

*Update:*
- `TestShallowParsedDataFactory.kt` - Remove `fmUpdatedMillis` parameter
- `NoteTestUtil.kt` - Remove `fmUpdatedMillis` from test data, remove `updated` from frontmatter string
- `ShallowNoteParserImplTest.kt` - Remove `fmUpdatedMillis` assertions, remove tests for missing/invalid `updated` field
- `MissingFrontMatterRequiredValueExceptionTest.kt` - Remove test case for missing `updated` field

*Add new test:*
- Add test verifying: when a note with `updated` in frontmatter is edited and re-indexed, the `updated` field remains unchanged

**7. Documentation (thorg-vault at `${THORG_ROOT}/dendron_notes/thorg-vault/`):**

*Modify:*
- `t.ext.data.type.note.updated.md` - Update to explain OS mtime usage, add `![[t.ext.tip.git.restore-modification-time-mtime]]`
- `t.ext.command.search.quick.updated-since.md` - Add `![[t.ext.data.type.note.updated]]`
- `t.ext.command.search.quick.in-subtree.updated-since.md` - Add `![[t.ext.data.type.note.updated]]`
- `t.ext.data.type.note.frontmatter.field.md` - Remove `updated` from required fields section

*Create:*
- `t.ext.tip.git.restore-modification-time-mtime.md` - New note explaining:
  - Why it's needed (newly checked out files have mtime as "brand new")
  - How to install `git-restore-mtime`
  - How to use it with bash function example:
    ```bash
    git.restore_modification_mtime () {
        echo.func "${@}";
        local dir="${1:-${PWD:?}}";
        git -C ${dir:?} restore-mtime || {
            echo.yellow "Failed to restore modification time.";
            return 1
        }
    }
    ```

*Delete:*
- `t.ext.data.type.note.frontmatter.field.updated.md`

### Files Likely Involved
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/markdown/shallowParse/data/ShallowParsedData.kt`
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/data/core/impl/NoteImpl.kt`
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/markdown/shallowParse/NoteShallowParserL1.kt`
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/mutate/newNote/impl/NewNoteFactoryImpl.kt`
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/index/fileChangeProcessor/FrontMatterUpdatedFieldLogic.kt`
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/Constants.kt`
- `thorgCore/src/jvmMain/kotlin/com/thorg/core/markdown/frontMatter/FrontMatter.kt`
- `thorgCoreTestTools/src/commonMain/kotlin/com/thorg/testsetup/TestShallowParsedDataFactory.kt`
- `thorgCore/src/jvmTest/kotlin/com/thorg/core/index/NoteTestUtil.kt`
- `thorgCore/src/jvmTest/kotlin/com/thorg/core/shallowParse/impl/ShallowNoteParserImplTest.kt`
- Various test files

### Patterns to Follow
- Keep `NoteFrontMatterMerger.kt` unchanged (has special `updated` handling for existing notes)
- Keep merge conflict test data unchanged
- Silently ignore `updated` if present in frontmatter (no error, don't extract)
- Existing notes should preserve their `updated` field when edited

## Acceptance Criteria
- [ ] `NoteImpl.updatedMillis()` returns `shallowParsed.osUpdatedMillis`
- [ ] `fmUpdatedMillis` field removed from `ShallowParsedData`
- [ ] Parser does not extract `updated` field (no error if missing or present)
- [ ] New notes created without `updated` in frontmatter
- [ ] Test exists verifying existing `updated` field preserved on edit
- [ ] `FrontMatterUpdatedFieldLogic.kt` deleted
- [ ] `copyWithUpdated()` deleted
- [ ] Relevant constants removed
- [ ] `NoteImplCompactJson` no longer includes `updated`
- [ ] All tests pass: `./gradlew jvmTest`
- [ ] Build succeeds: `./gradlew buildLibs`
- [ ] Documentation updated in thorg-vault

## Notes
- The search index (`IndexDocumentFactory`) uses `note.updatedMillis()` - no changes needed there since the method signature is unchanged
- `NoteFrontMatterMerger` has hardcoded special logic for `updated` field - keep this to handle merge conflicts in existing notes gracefully
- The `created` field was already removed in a separate effort
