---
spec: "com.thorg.core.kernel.vault.VaultDeregistration_WithVisitHistory_IntegTest"
status: PASSED
total: 2
passed: 2
failed: 0
skipped: 0
---

- GIVEN a vault with visit history
  - AND note is currently focused (no UNFOCUS sent)
    - [PASS] THEN deregistration succeeds without error and focus is cleared
  - AND vault is visited then deregistered
    - [PASS] THEN getVaultsForDeregistration() does NOT contain the deregistered vault
