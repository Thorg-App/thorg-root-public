---
spec: "com.thorg.core.kernel.noteLifeCycle.update.UpdatedFieldPreservedOnEditIntegTest"
status: PASSED
total: 4
passed: 4
failed: 0
skipped: 0
---

- UpdatedFieldPreservedOnEditIntegTest
  - GIVEN a note with existing 'updated' field in frontmatter
    - [PASS] THEN the note file contains the 'updated' field after creation
    - WHEN the note content is modified and saved
      - [PASS] AND the new content is present in the file
      - [PASS] AND the original content is no longer present
      - [PASS] THEN the 'updated' field value remains unchanged in the file
