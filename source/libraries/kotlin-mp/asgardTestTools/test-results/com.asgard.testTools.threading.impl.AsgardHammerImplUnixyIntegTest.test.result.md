---
spec: "com.asgard.testTools.threading.impl.AsgardHammerImplUnixyIntegTest"
status: PASSED
total: 2
passed: 2
failed: 0
skipped: 0
---

- hammerSimpleToStressTestInParallel
  - GIVEN a computer with more than 1 core
    - GIVEN standard AsgardHammer
      - WHEN used with counting up
        - [PASS] AND atomic count matches expected total
        - [PASS] THEN non-atomic count is less than expected total due to
