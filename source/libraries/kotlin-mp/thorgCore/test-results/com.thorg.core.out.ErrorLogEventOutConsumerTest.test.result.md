---
spec: "com.thorg.core.out.ErrorLogEventOutConsumerTest"
status: PASSED
total: 13
passed: 13
failed: 0
skipped: 0
---

- ErrorLogEventOutConsumer after hook
  - [PASS] WHEN cached events exist THEN they are flushed on hook
  - [PASS] WHEN new ERROR logged after hook THEN event is emitted directly
  - [PASS] WHEN new FATAL logged after hook THEN event is emitted directly
  - [PASS] WHEN non-error levels logged after hook THEN no events emitted
- ErrorLogEventOutConsumer before hook
  - [PASS] WHEN DATA_ERROR logged THEN event is NOT cached
  - [PASS] WHEN ERROR logged THEN event is cached
  - [PASS] WHEN FATAL logged THEN event is cached
  - [PASS] WHEN INFO logged THEN event is NOT cached
  - [PASS] WHEN WARN logged THEN event is NOT cached
- ErrorLogEventOutConsumer cache overflow
  - [PASS] WHEN more than 100 errors logged before hook THEN excess events are dropped
- ErrorLogEventOutConsumer circular recursion protection
  - [PASS] WHEN error emitted through consumer hooked to EventSystem THEN no circular recursion (completes within 1s)
- ErrorLogEventOutConsumer double hook
  - [PASS] WHEN hookEventSystem called twice THEN throws IllegalArgumentException
- ErrorLoggedEvent data
  - [PASS] WHEN event is created THEN all fields are populated correctly
