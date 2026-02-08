---
spec: "com.thorg.core.index.searchIndex.impl.focusedTests.VaultNameSearchIntegTest"
status: PASSED
total: 2
passed: 2
failed: 0
skipped: 0
---

- Vault name search with 2 vaults
  - GIVEN identical notes in two different vaults
    - [PASS] WHEN searching '1' THEN vault-1 note ranks higher than vault-2 note
    - [PASS] WHEN searching '2' THEN vault-2 note ranks higher than vault-1 note
