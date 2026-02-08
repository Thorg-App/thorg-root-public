---
spec: "com.asgard.core.threading.ReusableLatchIntegTest"
status: PASSED
total: 14
passed: 14
failed: 0
skipped: 0
---

- ResettableLatchIntegTest
  - GIVEN a brand new latch
    - [PASS] THEN awaiting should be instant
    - [PASS] THEN it should be settled
  - GIVEN a latch that becomes settled and is then reused
    - [PASS] WHEN reusing after settling THEN should create new deferred for next batch
  - GIVEN a latch used in concurrent environment
    - [PASS] WHEN many increments and decrements occur concurrently THEN should maintain correct state
  - GIVEN a latch with a nested operation pattern
    - [PASS] WHEN operations are nested (increment twice, then decrement twice) THEN should work correctly
  - GIVEN a latch with error conditions
    - [PASS] WHEN decrementing a settled latch THEN should throw IllegalStateException
  - GIVEN a latch with multiple awaiters
    - [PASS] WHEN multiple coroutines await the same latch THEN all should complete when latch settles
  - GIVEN a latch with multiple operations
    - [PASS] WHEN checking pending count THEN should reflect correct values
  - WHEN latch is 1
    - [PASS] Start awaiting (1), increment it (2), decrement it (1) (check that still waiting), decrement it -> should be settled
  - WHEN we increment it to 1
    - AND decrement it
      - [PASS] THEN awaiting should be instant
      - [PASS] THEN it should be settled
    - [PASS] THEN awaiting should timeout
    - [PASS] THEN it should not be settled
  - [PASS] should count down from (iterations * decrementThreadCount + 1) to 0
