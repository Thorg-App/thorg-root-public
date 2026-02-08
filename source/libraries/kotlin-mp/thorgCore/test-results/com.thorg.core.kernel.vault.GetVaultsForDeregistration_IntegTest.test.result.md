---
spec: "com.thorg.core.kernel.vault.GetVaultsForDeregistration_IntegTest"
status: PASSED
total: 2
passed: 2
failed: 0
skipped: 0
---

- GIVEN 2 vaults
  - WHEN vault-1 was last visited (most recent)
    - [PASS] THEN vault-2 appears first (least recent, most likely to deregister)
  - WHEN vault-2 was last visited (most recent)
    - [PASS] THEN vault-1 appears first (least recent, most likely to deregister)
