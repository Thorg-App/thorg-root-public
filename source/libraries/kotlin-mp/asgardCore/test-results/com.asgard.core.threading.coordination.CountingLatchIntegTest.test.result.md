---
spec: "com.asgard.core.threading.coordination.CountingLatchIntegTest"
status: PASSED
total: 7
passed: 7
failed: 0
skipped: 0
---

- CountingLatch concurrent operations
  - [PASS] should handle concurrent awaiters correctly
  - [PASS] should handle concurrent increments and decrements correctly
  - [PASS] should handle mixed concurrent operations with AsgardHammer
  - [PASS] should handle setCount to decrease count
  - [PASS] should handle setCount to increase count
  - [PASS] should properly block coroutines until latch reaches zero
  - [PASS] should properly reset when transitioning from zero to non-zero
