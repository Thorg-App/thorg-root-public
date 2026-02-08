# IMPLEMENTATION_REVIEWER__PUBLIC.md

## Summary

The implementation successfully removes the `updated` frontmatter field extraction and switches `NoteImpl.updatedMillis()` to use OS filesystem modification time (`osUpdatedMillis`). Core changes are correct and well-executed. However, there are test failures that need to be fixed and some acceptance criteria that were not met.

## Test Results

**Total test failures: 4**
- 1 pre-existing failure (asgardGit: SSH key test - unrelated)
- 3 failures related to this change (thorgCore)

## Issues

### #BLOCKING - Test File Resources Not Updated

**Files:**
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmTest/resources/NoteWriterImplTest/expected-note-to-write.md`
- `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmTest/resources/NoteWriterImplTest/expected-note-to-write-modified.md`

**Issue:** The IMPLEMENTOR updated the test source files to remove `updated` from frontmatter but forgot to update the **expected output** files. The expected files still contain `updated: 6666666666` which causes the `NoteFileWriterImplTest` to fail.

**Failing Tests:**
- `NoteFileWriterImplTest.should write the expected note to the file`
- `NoteFileWriterImplTest.should update the note content and write the modified note to the file`

**Fix Required:** Remove `updated: 6666666666` line from both expected files:
```diff
 ---
 title: Note
 id: 12345678
-updated: 6666666666
 ---
```

---

### #BLOCKING - Missing Test for Preserving Existing `updated` Field

**Acceptance Criteria:** "Test exists verifying existing `updated` field preserved on edit"

**Issue:** The plan explicitly required adding a new test to verify that when a note with an existing `updated` field in frontmatter is edited and re-indexed, the `updated` field remains unchanged in the frontmatter.

The IMPLEMENTOR noted "KEPT (NoteFrontMatterMerger unchanged)" but this is insufficient. The `NoteFrontMatterMerger` is for git conflict resolution, not for normal note editing. The required test should verify the general case of editing a note preserves its `updated` field.

**Fix Required:** Add an integration test that:
1. Creates/uses a note with `updated` field in frontmatter
2. Edits the note content
3. Verifies the `updated` field value remains unchanged in the file

---

### #BLOCKING - NoteUpdatesSanityCheckIntegTest Failure

**File:** `/usr/local/workplace/mirror/thorg-root-mirror-1/source/libraries/kotlin-mp/thorgCore/src/jvmTest/kotlin/com/thorg/core/index/searchIndex/impl/noteUpdatesTest/integ/NoteUpdatesSanityCheckIntegTest.kt`

**Issue:** The test at line 77 calls `getSearchTestCasesAcrossVaultNoteMetadataDependent()` which expects notes to be returned sorted by update date. With the change to OS filesystem modification time, test files extracted from git all have identical timestamps, causing the sort order to be indeterminate.

**Analysis:** This is a legitimate test infrastructure issue caused by the architectural change. The test expectation is valid - empty queries should return notes sorted by update date. However, the test data setup now produces notes with identical timestamps.

**Options to Fix:**
1. **Recommended:** Modify the test to touch files with different timestamps before indexing
2. Skip this specific test case with a comment explaining the limitation
3. Modify the test vault setup to use `git-restore-mtime` or similar

---

### IMPORTANT - Documentation Not Updated (Out of Scope But Required)

**Acceptance Criteria:** "Documentation updated in thorg-vault"

**Issue:** The thorg-vault documentation was NOT updated. The plan specified:
- Modify `t.ext.data.type.note.updated.md` - explain OS mtime usage
- Modify `t.ext.data.type.note.frontmatter.field.md` - remove `updated` from required fields
- Create `t.ext.tip.git.restore-modification-time-mtime.md` - new note
- Delete `t.ext.data.type.note.frontmatter.field.updated.md`

The IMPLEMENTOR marked this as "out of scope" but it was explicitly listed in the acceptance criteria. The documentation at:
- `/usr/local/workplace/mirror/thorg-root-mirror-1/dendron_notes/thorg-vault/t.ext.data.type.note.updated.md` - still says "Front-matter stored value"
- `/usr/local/workplace/mirror/thorg-root-mirror-1/dendron_notes/thorg-vault/t.ext.data.type.note.frontmatter.field.md` - still lists `updated` under "For now required as well"

**Fix Required:** Either:
1. Update the documentation as specified in the plan, OR
2. Get explicit sign-off that documentation updates will be handled in a separate task

---

## Acknowledgments - What Was Done Well

1. **Core implementation is correct:**
   - `NoteImpl.updatedMillis()` properly returns `shallowParsed.osUpdatedMillis`
   - `fmUpdatedMillis` field correctly removed from `ShallowParsedData`
   - `FrontMatterUpdatedFieldLogic.kt` properly deleted
   - Parser correctly stopped extracting `updated` field
   - New notes no longer include `updated` in frontmatter

2. **Dead code cleanup was thorough:**
   - Constants removed
   - `copyWithUpdated()` removed
   - Related tests properly updated/removed

3. **NoteFrontMatterMerger correctly preserved** - keeping the merge conflict handling intact is important for existing notes

4. **Good documentation in IMPLEMENTOR__PUBLIC.md** - clear summary of changes made

## Summary of Required Actions

| Priority | Item | Status |
|----------|------|--------|
| BLOCKING | Fix expected test resource files | TODO |
| BLOCKING | Add test for preserving `updated` field on edit | TODO |
| BLOCKING | Fix or skip `NoteUpdatesSanityCheckIntegTest` | TODO |
| IMPORTANT | Update thorg-vault documentation | TODO or DEFER |

All BLOCKING items must be resolved before merge.
