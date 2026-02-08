# DOC_FIXER__PUBLIC.md - Updated Frontmatter Field Removal

## Summary

Reviewed documentation after the removal of the `updated` frontmatter field from the codebase.

## Documentation Status

### CLAUDE.md Files
**No Updates Needed**
- No references to `fmUpdated` or `FrontMatterUpdatedFieldLogic` in any CLAUDE.md files
- No references to frontmatter `updated` field handling in ai_input/memory directories

### Deep Memory Files
**No Updates Needed**
- Checked all deep memory files in kotlin-mp and thorg-root - none contain references to the removed functionality

### Thorg-Vault Documentation
**Updated by IMPLEMENTOR (Verified Appropriate)**
- `t.ext.data.type.note.updated.md` - Correctly updated to explain OS mtime usage
- `t.ext.data.type.note.frontmatter.field.md` - Correctly removed `updated` from required fields
- `t.ext.tip.git.restore-modification-time-mtime.md` - New note appropriately created
- `t.ext.data.type.note.frontmatter.field.updated.md` - Correctly deleted

### Code Comments
**Appropriate**
- Test files contain clear comments explaining why certain tests are skipped (OS mtime vs frontmatter timestamps)
- Comments in test cases explain the behavioral change

## Issues Found (Broken Wiki Links)

The following notes now contain broken links to the deleted note `t.ext.data.type.note.frontmatter.field.updated`:

| Note | Issue |
|------|-------|
| `t.int.vsc.feature.note-lifecycle.update.keep-updated-field-up-to-date.md` | 4 broken links; entire note describes obsolete feature |
| `t.int.kotlin.libs.our.mp.thorg.Core.class.FrontmatterUpdatedFieldLogic.md` | 1 broken link; references deleted class |
| `t.int.vsc.design.moving-updated-out-of-frontmatter-into-separate-file.md` | 1 broken link; discusses alternative approaches now moot |

### Recommendation

These notes should be archived (prefix with `archive.`) since:
1. They describe the now-deleted `FrontMatterUpdatedFieldLogic` class
2. They discuss approaches that were not taken (moved to OS mtime instead)
3. They contain broken wiki links to deleted notes

Note: The test case note `t.int.kotlin.libs.our.mp.thorg.Core.search.tc.sort-by-visit-history-date.md` (id: 5lrg53oc3h0y3z8k4fx8ttt) mentions "update dates" but remains valid since:
- It references the concept of sorting by visited date with update date as fallback
- The actual update date source (OS mtime vs frontmatter) is an implementation detail
- The test case itself now uses `expectedNoteNames` instead of `orderedNoteNames` per code comments

## No Changes Made

No documentation changes were made by DOC_FIXER. The broken wiki links represent historical documentation that should be reviewed by the project owner for archival, but this is a decision outside the scope of automated documentation fixes.
