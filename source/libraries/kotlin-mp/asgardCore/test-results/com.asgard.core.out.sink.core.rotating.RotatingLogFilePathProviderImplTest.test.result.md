---
spec: "com.asgard.core.out.sink.core.rotating.RotatingLogFilePathProviderImplTest"
status: PASSED
total: 7
passed: 7
failed: 0
skipped: 0
---

- RotatingLogFilePathProviderImpl
  - file path management
    - [PASS] caches current file efficiently
    - [PASS] provides different files for different dates
    - [PASS] provides same file for timestamps on same date
  - state management
    - [PASS] tracks current file and date correctly
  - timezone handling
    - [PASS] handles UTC midnight boundary correctly
    - [PASS] handles year boundary correctly
    - [PASS] uses UTC timezone for date determination
