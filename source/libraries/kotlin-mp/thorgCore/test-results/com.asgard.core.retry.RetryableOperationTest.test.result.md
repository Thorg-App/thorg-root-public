---
spec: "com.asgard.core.retry.RetryableOperationTest"
status: PASSED
total: 5
passed: 5
failed: 0
skipped: 0
---

- RetryableOperation integration tests
  - GIVEN a successful operation
    - [PASS] WHEN executed THEN should succeed without retry
  - GIVEN an operation that fails once then succeeds
    - [PASS] WHEN executed THEN should retry once and succeed
  - GIVEN an operation that fails twice
    - [PASS] WHEN executed THEN should fail after one retry
  - GIVEN an operation with custom parameters
    - [PASS] WHEN executed THEN should use custom operation name and input type
  - GIVEN retry timing verification
    - [PASS] WHEN operation fails THEN should respect the retry delay
