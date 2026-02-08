---
spec: "com.asgard.core.threading.delayedTaskScheduler.DelayedTaskSchedulerJvmTest"
status: PASSED
total: 18
passed: 18
failed: 0
skipped: 0
---

- DelayedTaskSchedulerJvmTest
  - [PASS] Await blocks until task completes
  - [PASS] Await propagates exceptions from failed tasks
  - [PASS] Await returns immediately for aborted task
  - [PASS] Handles high load with many rapid schedule/abort cycles
  - [PASS] Multiple aborts on same handle are idempotent
  - [PASS] Multiple tasks scheduled simultaneously execute correctly
  - [PASS] Run task with 0 delay
  - Scheduled task that is cancelled does NOT run
    - [PASS] If we await on the handle we should get a cancellation exception thrown to us
    - [PASS] Is completed is marked as true right away
    - [PASS] The task never ran
    - [PASS] We delay to make sure task would have had time to run if not cancelled
  - [PASS] Task throwing exception doesn't crash scheduler
  - WHEN we schedule 2 tasks with out of order delays
    - [PASS] Both tasks complete
    - [PASS] The one with shorter delay runs first
  - [PASS] Zero delay executes almost immediately
  - active handles clean up testing
    - [PASS] Completed tasks are removed from activeHandles
    - [PASS] Handles clean up of very long delays without leaving garbage in active handles
- close
  - [PASS] Close properly cancels all pending tasks
