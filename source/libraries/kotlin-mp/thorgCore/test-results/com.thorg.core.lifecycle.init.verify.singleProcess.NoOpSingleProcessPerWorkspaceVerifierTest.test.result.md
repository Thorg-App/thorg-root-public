---
spec: "com.thorg.core.lifecycle.init.verify.singleProcess.NoOpSingleProcessPerWorkspaceVerifierTest"
status: PASSED
total: 4
passed: 4
failed: 0
skipped: 0
---

- NoOpSingleProcessPerWorkspaceVerifier
  - GIVEN INSTANCE singleton
    - [PASS] THEN should return the same instance
  - GIVEN close is called
    - [PASS] THEN should complete without exception (no-op)
  - GIVEN hasVerified property
    - [PASS] THEN should always return true
  - GIVEN verifyRecordSideEffects is called
    - [PASS] THEN should complete without exception (no-op)
