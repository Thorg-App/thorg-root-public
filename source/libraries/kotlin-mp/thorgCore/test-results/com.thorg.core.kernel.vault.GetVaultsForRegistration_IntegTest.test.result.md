---
spec: "com.thorg.core.kernel.vault.GetVaultsForRegistration_IntegTest"
status: PASSED
total: 6
passed: 6
failed: 0
skipped: 0
---

- GetVaultsForRegistration_IntegTest
  - GIVEN workspace with directory having malformed root.md (no id)
    - [PASS] WHEN getVaultsForRegistration THEN that directory is NOT included
  - GIVEN workspace with directory having no root.md
    - [PASS] WHEN getVaultsForRegistration THEN that directory is NOT included
  - GIVEN workspace with hidden directory having valid root.md
    - [PASS] WHEN getVaultsForRegistration THEN that hidden directory is NOT included
  - GIVEN workspace with multiple eligible directories
    - [PASS] WHEN getVaultsForRegistration THEN returns all eligible directories
  - GIVEN workspace with one registered vault AND one unregistered eligible directory
    - [PASS] WHEN getVaultsForRegistration THEN returns only the unregistered directory
  - GIVEN workspace with only registered vaults (no unregistered eligible directories)
    - [PASS] WHEN getVaultsForRegistration THEN returns empty list
