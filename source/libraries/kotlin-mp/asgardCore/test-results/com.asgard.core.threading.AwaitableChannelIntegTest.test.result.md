---
spec: "com.asgard.core.threading.AwaitableChannelIntegTest"
status: PASSED
total: 7
passed: 7
failed: 0
skipped: 0
---

- AwaitableChannel awaiting functionality
  - [PASS] should await completion even when processing fails
  - [PASS] should await completion of multiple events processing
  - [PASS] should await completion of single event processing
  - [PASS] should await immediately when no events are enqueued
  - [PASS] should handle concurrent enqueueing and awaiting
  - [PASS] should handle multiple sequential await calls
  - [PASS] should prevent multiple consumers
