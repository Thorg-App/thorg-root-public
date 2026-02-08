---
spec: "com.thorg.core.data.dendron.impl.DendronYamlImplTest"
status: PASSED
total: 12
passed: 12
failed: 0
skipped: 0
---

- GIVEN mixed vaults: regular + self-contained (commit 33d4a09)
  - [PASS] SHOULD have regular vault name from directory
  - [PASS] SHOULD have self-contained vault name from notes subdirectory
  - [PASS] SHOULD resolve regular vault path directly
  - [PASS] SHOULD resolve self-contained vault path to notes subdirectory
  - [PASS] SHOULD return both vaults
- GIVEN single regular vault (commit 1532e79)
  - [PASS] SHOULD have vault name derived from directory name
  - [PASS] SHOULD resolve vault path relative to dendron.yml location
  - [PASS] SHOULD return exactly one vault
- GIVEN two regular vaults (commit f5987b7)
  - [PASS] SHOULD have vault names derived from directory names
  - [PASS] SHOULD preserve vault order from dendron.yml
  - [PASS] SHOULD return both vaults
- GIVEN vault idempotency across multiple calls
  - [PASS] SHOULD return same vault instances on repeated calls
