---
spec: "com.asgard.core.threading.extensions.DeferredExtensionsTest"
status: PASSED
total: 7
passed: 7
failed: 0
skipped: 0
---

- awaitCatching
  - GIVEN a Deferred that is cancelled
    - [PASS] WHEN awaitCatching is called THEN rethrows CancellationException and logs info
  - GIVEN a Deferred that throws a non-cancellation exception
    - [PASS] WHEN awaitCatching is called THEN returns failure result and logs warning
  - GIVEN a Deferred with whatAreWeWaitingFor parameter
    - [PASS] WHEN cancellation occurs THEN includes description in info message
    - [PASS] WHEN non-cancellation exception occurs THEN includes description in warning message
  - GIVEN a successful Deferred
    - [PASS] WHEN awaitCatching is called THEN returns success result
  - GIVEN exception logging verification
    - [PASS] WHEN cancellation occurs THEN logs exception with proper ValType
    - [PASS] WHEN non-cancellation exception occurs THEN logs exception with proper ValType
