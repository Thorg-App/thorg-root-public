---
spec: "com.thorg.devCli.shellWrapped.vault.prepareExternalHierarchyForPublish.ValidationReportTest"
status: PASSED
total: 6
passed: 6
failed: 0
skipped: 0
---

- ValidationReportTest
  - ValidationIssue.IssueType
    - [PASS] SHOULD have all expected issue types
  - toJson
    - [PASS] SHOULD be parseable JSON
    - [PASS] SHOULD serialize empty report correctly
    - [PASS] SHOULD serialize report with issues correctly
    - [PASS] SHOULD set hasErrors to false when no issues exist
    - [PASS] SHOULD set hasErrors to true when issues exist
