---
spec: "com.thorg.core.git.conflict.ThorgGitNoteConflictResolverTest"
status: PASSED
total: 8
passed: 8
failed: 0
skipped: 0
---

- resolveConflicts
  - WHEN file is not a markdown file
    - [PASS] THEN file is returned as is
  - WHEN there is conflict
    - WHEN_extra_fields_in_front_matter_without_clash_THEN_resolve
      - [PASS] THEN conflict is resolved as expected
    - WHEN_markdown_has_conflict_THEN_resolve
      - [PASS] THEN conflict is resolved as expected
    - WHEN_markdown_has_conflict_and_has_some_common_THEN_resolve
      - [PASS] THEN conflict is resolved as expected
    - WHEN_no_conflicts_THEN_resolve_as_is
      - [PASS] THEN conflict is resolved as expected
    - WHEN_ours_has_quotes_on_title_and_theirs_doesnt_THEN_resolve
      - [PASS] THEN conflict is resolved as expected
    - WHEN_updated_is_winning_in_ours_THEN_resolve
      - [PASS] THEN conflict is resolved as expected
    - WHEN_updated_is_winning_in_theirs_THEN_resolve
      - [PASS] THEN conflict is resolved as expected
