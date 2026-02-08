---
spec: "com.thorg.server.setup.startup.factory.nonMicronaut.ThorgBackendConfigTest"
status: PASSED
total: 17
passed: 17
failed: 0
skipped: 0
---

- ThorgBackendConfigTest
  - [PASS] Should default to false when devOptions is present but disableFileWatcher is omitted
  - [PASS] Should default to false when disableFileWatcher field is not present
  - [PASS] Should fail when extra field is added
  - [PASS] Should fail when required field is missing
  - [PASS] Should parse config with disableFileWatcher set to false
  - [PASS] Should parse config with disableFileWatcher set to true
  - [PASS] should work with valid config
- advancedConfig section
  - [PASS] SHOULD fail when advancedConfig section is missing
  - [PASS] SHOULD fail when logLevel field is missing
  - [PASS] SHOULD fail when logLevel value is invalid
  - [PASS] SHOULD parse all valid LogLevel values
  - [PASS] SHOULD provide configured log level in parsed config
- visit config section
  - [PASS] SHOULD accept autoUnfocusTtlMillis of 0
  - [PASS] SHOULD accept large autoUnfocusTtlMillis values
  - [PASS] SHOULD fail when autoUnfocusTtlMillis field is missing
  - [PASS] SHOULD fail when autoUnfocusTtlMillis is negative
  - [PASS] SHOULD parse config with autoUnfocusTtlMillis
