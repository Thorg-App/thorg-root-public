---
spec: "com.thorg.core.index.linkIndex.deletion.ValidateIndexesAreCleanAfterAllNotesDeletedIntegTest"
status: PASSED
total: 4
passed: 4
failed: 0
skipped: 0
---

- Make sure indexes that had something get cleaned up when notes are deleted.
  - FIRST we made sure indexes had something in them, THEN we deleted all notes
    - [PASS] Verify incoming index is empty
    - [PASS] Verify outgoing index is empty
    - [PASS] Verify unresolved index is empty post addition of missing note
    - [PASS] Verify unresolved index is empty post deletion
