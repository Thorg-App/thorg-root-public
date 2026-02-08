---
spec: "com.thorg.core.index.searchIndex.impl.edgeCases.WeShouldNotCareAboutFilesOutsideVaultsIntegTest"
status: PASSED
total: 4
passed: 4
failed: 0
skipped: 0
---

- [WeShouldNotCareAboutFilesOutsideVaultsIntegTest]: GIVEN one note in vault, one nested in vault, one in siblind directory, one in worksapce
  - [PASS] THEN we should NOT find nested note
  - [PASS] THEN we should NOT find note in non-vault directory under workspace
  - [PASS] THEN we should NOT find note in workspace
  - [PASS] THEN we should be able to find valid note in vault
