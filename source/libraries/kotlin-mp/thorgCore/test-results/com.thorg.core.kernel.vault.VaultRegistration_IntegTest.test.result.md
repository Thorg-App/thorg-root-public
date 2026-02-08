---
spec: "com.thorg.core.kernel.vault.VaultRegistration_IntegTest"
status: PASSED
total: 18
passed: 18
failed: 0
skipped: 0
---

- VaultRegistration_IntegTest
  - GIVEN a directory NOT registered as vault
    - WHEN deregistering
      - [PASS] THEN throws VaultNotRegisteredException
  - GIVEN a directory already registered as vault
    - WHEN attempting to register again
      - [PASS] THEN throws VaultAlreadyExistsException
  - GIVEN a new directory not registered as vault
    - WHEN directory does NOT exist
      - [PASS] AND root.md is created
      - [PASS] AND vault is registered successfully
      - [PASS] THEN directory is created
    - WHEN directory has NO root.md
      - [PASS] AND result.rootMdCreated is true
      - [PASS] THEN vault is registered AND root.md is created
    - WHEN directory has VALID root.md
      - [PASS] AND result.rootMdCreated is false
      - [PASS] THEN vault is registered AND root.md is NOT modified
    - WHEN directory has root.md WITHOUT id field
      - [PASS] THEN throws VaultRootMdMalformedException AND vault is NOT registered
  - GIVEN a registered vault
    - WHEN deregistering
      - [PASS] AND files on disk remain unchanged
      - [PASS] AND returns the removed vault
      - [PASS] THEN vault is removed from config
  - GIVEN vault with existing note files
    - WHEN registering vault
      - [PASS] AND multiple existing notes are all indexed
      - [PASS] THEN notes are indexed and searchable
  - workspace config vault path storage
    - [PASS] AND vault path does NOT contain absolute path prefix
    - [PASS] AND workspace_config.json is valid JSON with vault configs as objects
    - [PASS] THEN vault path is stored as relative path in workspace_config.json
