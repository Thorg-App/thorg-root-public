---
spec: "com.thorg.core.data.core.vault.impl.VaultConfigStoreImplTest"
status: PASSED
total: 6
passed: 6
failed: 0
skipped: 0
---

- VaultConfigStore
  - read
    - [PASS] GIVEN config file does not exist WHEN read THEN returns null
    - [PASS] GIVEN config file exists with vaults WHEN read THEN returns snapshot
  - round-trip
    - [PASS] WHEN write then read THEN returns same data
  - write
    - [PASS] GIVEN empty config WHEN write THEN creates file with empty vaults
    - [PASS] GIVEN existing config WHEN write new config THEN overwrites
    - [PASS] GIVEN new config WHEN write THEN persists to file
