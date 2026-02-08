---
spec: "com.asgard.core.threading.extensions.SuspendExtensionsCatchingDemoTest"
status: PASSED
total: 4
passed: 4
failed: 0
skipped: 0
---

- catching extension
  - [PASS] catches exception and calls error handler
  - [PASS] executes block successfully when no exception
  - [PASS] rethrows CancellationException
  - [PASS] rethrows if error handler throws exception
