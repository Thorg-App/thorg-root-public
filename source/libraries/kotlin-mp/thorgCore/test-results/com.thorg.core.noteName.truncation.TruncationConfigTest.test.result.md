---
spec: "com.thorg.core.noteName.truncation.TruncationConfigTest"
status: PASSED
total: 20
passed: 20
failed: 0
skipped: 0
---

- GIVEN TruncationConfig
  - WHEN creating with edge case combinations
    - [PASS] THEN should handle boundary valid values
    - [PASS] THEN should handle multiple validation failures (beginningPercentage checked first)
  - WHEN creating with invalid beginningPercentage
    - [PASS] THEN should throw exception for extreme negative value
    - [PASS] THEN should throw exception for negative value
    - [PASS] THEN should throw exception for value > 100
  - WHEN creating with invalid endPercentage
    - [PASS] THEN should throw exception for extreme positive value
    - [PASS] THEN should throw exception for negative value
    - [PASS] THEN should throw exception for value > 100
  - WHEN creating with percentages that don't sum to 100
    - [PASS] THEN should throw exception for both values at boundaries but wrong sum
    - [PASS] THEN should throw exception for extreme case
    - [PASS] THEN should throw exception when sum is greater than 100
    - [PASS] THEN should throw exception when sum is less than 100
  - WHEN creating with valid parameters
    - [PASS] THEN should create with 0/100 split
    - [PASS] THEN should create with 100/0 split
    - [PASS] THEN should create with 50/50 split
    - [PASS] THEN should create with custom valid values
    - [PASS] THEN should create with default values
  - WHEN testing data class behavior
    - [PASS] THEN should support copy
    - [PASS] THEN should support equality
    - [PASS] THEN should validate even when created via copy
