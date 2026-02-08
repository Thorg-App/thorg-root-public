---
spec: "com.thorg.core.data.config.workspaceJsonConfig.WorkspaceConfigJsonTest"
status: PASSED
total: 12
passed: 12
failed: 0
skipped: 0
---

- WorkspaceConfigJson
  - read
    - [PASS] should successfully read a valid workspace config file
    - [PASS] should successfully read config when doc format field is missing
    - [PASS] should successfully read config when top-level doc field is missing
    - [PASS] should successfully read config when vaults doc field is missing
    - [PASS] should successfully read minimal config with only data fields (no doc fields)
    - [PASS] should throw exception when JSON is not an object
    - [PASS] should throw exception when file contains invalid JSON
    - [PASS] should throw exception when vaults field is missing
  - round-trip
    - [PASS] should maintain data integrity through read-write cycle
  - write
    - [PASS] should preserve unknown fields from previous read
    - [PASS] should write a valid workspace config file
    - [PASS] should write valid JSON without prior read
