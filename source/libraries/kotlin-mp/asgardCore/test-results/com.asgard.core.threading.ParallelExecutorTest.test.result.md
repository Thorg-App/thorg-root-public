---
spec: "com.asgard.core.threading.ParallelExecutorTest"
status: PASSED
total: 11
passed: 11
failed: 0
skipped: 0
---

- ParallelExecutorIntegTest - List<TIn>.runInParallel extension function
  - exception handling
    - [PASS] should separate successful and failed results
  - [PASS] should apply the given function to each input in parallel
  - timeout behavior
    - [PASS] should throw TimeoutCancellationException when timeout is exceeded
- ParallelExecutorIntegTest - runInParallel
  - [PASS] basic execution sanity check/demo
  - exception handling
    - [PASS] WHEN all tasks throw exceptions THEN all should be captured in Result.Failure
    - [PASS] WHEN some tasks throw exceptions THEN they should be captured in Result.Failure
  - timeout behavior
    - [PASS] WHEN some tasks complete before timeout THEN should still throw TimeoutCancellationException
    - [PASS] WHEN task exceeds the timeout THEN should throw TimeoutCancellationException
- ParallelExecutorIntegTest - runInParallelRethrowsFirstException
  - [PASS] basic execution sanity check/demo
  - exception handling
    - WHEN exception is thrown
      - [PASS] tasks that have ran prior to exception thrown should complete (others should not)
  - timeout behavior
    - [PASS] WHEN task exceeds the timeout THEN should throw TimeoutCancellationException and not complete task
