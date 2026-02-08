---
spec: "com.thorg.core.data.core.vault.impl.VaultRegistryImplTest"
status: PASSED
total: 9
passed: 9
failed: 0
skipped: 0
---

- VaultRegistry
  - add
    - [PASS] GIVEN empty registry WHEN add vault THEN vault is added
    - [PASS] GIVEN existing vault WHEN add different vault THEN both vaults exist
    - [PASS] GIVEN vault already exists WHEN add same path THEN throws VaultAlreadyExistsException
  - getAll
    - [PASS] GIVEN empty registry WHEN getAll THEN returns empty list
    - [PASS] GIVEN multiple vaults WHEN getAll THEN returns all vaults
  - getByPath
    - [PASS] GIVEN vault does not exist WHEN getByPath THEN returns null
    - [PASS] GIVEN vault exists WHEN getByPath THEN returns vault
  - remove
    - [PASS] GIVEN vault does not exist WHEN remove THEN returns null
    - [PASS] GIVEN vault exists WHEN remove THEN returns removed vault
