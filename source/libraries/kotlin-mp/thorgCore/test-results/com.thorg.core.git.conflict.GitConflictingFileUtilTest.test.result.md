---
spec: "com.thorg.core.git.conflict.GitConflictingFileUtilTest"
status: PASSED
total: 2
passed: 2
failed: 0
skipped: 0
---

- getMarkdownPartOfConflict
  - WHEN_conflicting_markdown_THEN_leave_as_conflict
    - [PASS] THEN we are able to get expected markdown content
  - WHEN_markdown_same_THEN_provide_without_conflict
    - [PASS] THEN we are able to get expected markdown content
