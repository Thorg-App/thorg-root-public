---
spec: "com.thorg.core.lifecycle.init.init_tracking.InitializationTrackerImplTest"
status: PASSED
total: 2
passed: 2
failed: 0
skipped: 0
---

- InitializationTrackerImpl error tracking
  - [PASS] WHEN getInitializationError() called on new tracker THEN returns null
  - [PASS] WHEN markInitializationFailed() called THEN getInitializationError() returns the error
