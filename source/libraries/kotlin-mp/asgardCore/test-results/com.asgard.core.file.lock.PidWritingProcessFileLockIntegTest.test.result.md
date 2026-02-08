---
spec: "com.asgard.core.file.lock.PidWritingProcessFileLockIntegTest"
status: PASSED
total: 4
passed: 4
failed: 0
skipped: 0
---

- PidWritingProcessFileLockIntegTest
  - GIVEN PidWritingProcessFileLock
    - WHEN acquire is called
      - [PASS] THEN should acquire the lock and write PID to the file
    - WHEN close is called (via AsgardCloseable)
      - [PASS] THEN should release the lock
    - WHEN isHeld is checked before acquire
      - [PASS] THEN should return false
    - WHEN release is called after acquire
      - [PASS] THEN should release the lock
