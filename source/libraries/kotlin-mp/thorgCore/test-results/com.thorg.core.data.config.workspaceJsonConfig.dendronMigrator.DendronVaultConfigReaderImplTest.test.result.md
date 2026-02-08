---
spec: "com.thorg.core.data.config.workspaceJsonConfig.dendronMigrator.DendronVaultConfigReaderImplTest"
status: PASSED
total: 12
passed: 12
failed: 0
skipped: 0
---

- DendronVaultConfigReaderImpl
  - GIVEN GitDrivenTester repo
    - [PASS] SHOULD handle mixed vaults: regular + self-contained (commit 33d4a09)
    - [PASS] SHOULD parse single regular vault (commit 1532e79)
    - [PASS] SHOULD parse two regular vaults (commit f5987b7)
  - GIVEN inline YAML
    - [PASS] THEN appends /notes for self-contained vault
    - [PASS] THEN handles mixed vaults correctly
    - [PASS] THEN handles selfContained=false as regular vault
    - [PASS] THEN parses empty vault list
    - [PASS] THEN parses multiple vaults preserving order
    - [PASS] THEN parses single vault correctly
    - [PASS] THEN parses vault with nested path
    - [PASS] THEN throws for invalid vault entry (missing fsPath)
    - [PASS] THEN throws for missing vaults section
