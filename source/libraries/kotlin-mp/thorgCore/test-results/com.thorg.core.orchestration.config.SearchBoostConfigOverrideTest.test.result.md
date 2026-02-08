---
spec: "com.thorg.core.orchestration.config.SearchBoostConfigOverrideTest"
status: PASSED
total: 5
passed: 5
failed: 0
skipped: 0
---

- SearchBoostConfigOverride
  - GIVEN default instance (all fields null)
    - [PASS] THEN all fields are null
  - GIVEN override with multiple fields set
    - [PASS] THEN specified fields have values
    - [PASS] THEN unspecified fields are null
  - GIVEN override with single field set
    - [PASS] THEN only that field has value
    - [PASS] THEN other fields are null
