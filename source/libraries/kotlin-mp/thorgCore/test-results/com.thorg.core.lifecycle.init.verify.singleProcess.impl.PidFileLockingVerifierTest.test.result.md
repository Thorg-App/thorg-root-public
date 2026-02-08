---
spec: "com.thorg.core.lifecycle.init.verify.singleProcess.impl.PidFileLockingVerifierTest"
status: PASSED
total: 6
passed: 6
failed: 0
skipped: 0
---

- PidFileLockingVerifier
  - GIVEN a PidFileLockingVerifier
    - WHEN verifyRecordSideEffects is called and lock acquisition fails
      - [PASS] THEN hasVerified should return false
      - [PASS] THEN should throw PidFileAlreadyHeldByAnotherProcess
    - WHEN verifyRecordSideEffects is called and lock acquisition succeeds
      - [PASS] THEN hasVerified should return true
      - [PASS] THEN should acquire the lock successfully
  - GIVEN close is called
    - [PASS] THEN should delegate to pidWritingProcessFileLock.close
  - GIVEN hasVerified property
    - [PASS] THEN should delegate to pidWritingProcessFileLock.isHeld
