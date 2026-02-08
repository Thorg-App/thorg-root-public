---
spec: "com.asgard.core.threading.extensions.SuspendExtensionsCatchingReturnsDemoTest"
status: PASSED
total: 4
passed: 4
failed: 0
skipped: 0
---

- catchingReturns extension
  - [PASS] rethrows CancellationException
  - [PASS] rethrows if error handler throws exception
  - [PASS] returns fallback value when exception occurs
  - [PASS] returns value when no exception
