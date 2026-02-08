---
spec: "com.asgard.core.threading.coordination.FlagLatchIntegTest"
status: PASSED
total: 9
passed: 9
failed: 0
skipped: 0
---

- FlagLatch concurrent operations
  - [PASS] should allow immediate continuation when flag is already true
  - [PASS] should block coroutines when flag is false and release when set to true
  - [PASS] should handle concurrent getValue and setValue operations
  - [PASS] should handle mixed concurrent operations with blocking and non-blocking awaits
  - [PASS] should handle multiple concurrent awaiters
  - [PASS] should handle rapid toggling of flag state
  - [PASS] should handle setting flag to same value multiple times
  - [PASS] should handle toggling flag from true to false and back
  - [PASS] should properly reset when transitioning from true to false to true again
