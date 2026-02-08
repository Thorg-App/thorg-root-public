---
spec: "com.thorg.core.kernel.vault.VaultDeregistration_IntegTest"
status: PASSED
total: 7
passed: 7
failed: 0
skipped: 0
---

- VaultDeregistration_IntegTest
  - GIVEN vault WAS registered
    - AND we deregister it
      - [PASS] THEN WorkspaceConfigJson is updated (vault removed from config file)
      - [PASS] THEN getVaultsForDeregistration() does NOT contain it anymore
      - [PASS] THEN kernel.workspace().getVaults() does NOT contain it anymore
  - GIVEN vault is NOT registered
    - AND deregister attempt
      - [PASS] THEN throws VaultNotRegisteredException
  - GIVEN vault with indexed notes
    - WHEN deregistering vault
      - [PASS] AND multiple notes are all de-indexed
      - [PASS] AND notes in other vaults remain indexed
      - [PASS] THEN notes are de-indexed and NOT searchable
