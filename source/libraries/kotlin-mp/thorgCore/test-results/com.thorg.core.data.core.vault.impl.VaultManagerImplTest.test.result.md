---
spec: "com.thorg.core.data.core.vault.impl.VaultManagerImplTest"
status: PASSED
total: 9
passed: 9
failed: 0
skipped: 0
---

- VaultManager
  - addVault
    - [PASS] GIVEN duplicate vault WHEN addVault THEN throws VaultAlreadyExistsException
    - [PASS] GIVEN new vault WHEN addVault THEN persists to config store
  - getByPath
    - [PASS] GIVEN existing vault WHEN getByPath THEN returns vault
    - [PASS] GIVEN non-existent vault WHEN getByPath THEN returns null
  - getOrCreate
    - [PASS] GIVEN existing vault WHEN getOrCreate THEN returns existing without persisting
    - [PASS] GIVEN new directory WHEN getOrCreate THEN creates and persists new vault
  - getVaults
    - [PASS] GIVEN multiple vaults WHEN getVaults THEN returns all vaults
  - removeVault
    - [PASS] GIVEN existing vault WHEN removeVault THEN persists updated state
    - [PASS] GIVEN non-existent vault WHEN removeVault THEN returns null
