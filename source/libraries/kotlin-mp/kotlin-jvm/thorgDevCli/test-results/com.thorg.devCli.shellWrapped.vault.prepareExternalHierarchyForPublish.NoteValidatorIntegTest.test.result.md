---
spec: "com.thorg.devCli.shellWrapped.vault.prepareExternalHierarchyForPublish.NoteValidatorIntegTest"
status: PASSED
total: 7
passed: 7
failed: 0
skipped: 0
---

- NoteValidator
  - [PASS] SHOULD NOT report missing doc notes when note IDs are in exempt list
  - [PASS] SHOULD detect broken links and forbidden words
  - [PASS] SHOULD detect empty notes
  - [PASS] SHOULD detect missing doc notes when THORG_ROOT is set
  - [PASS] SHOULD pass validation for clean notes
  - [PASS] SHOULD report error when THORG_ROOT is not set
  - [PASS] SHOULD still report non-exempt missing doc notes
