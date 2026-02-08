---
spec: "com.thorg.core.health.impl.DeepHealthCheckerImpl__DirectoryMonitoring__IntegTest"
status: PASSED
total: 3
passed: 3
failed: 0
skipped: 0
---

- checkDirectoryMonitoring via ThorgKernel
  - [PASS] WHEN health check is run multiple times THEN all should succeed
  - [PASS] WHEN health check is run via kernel THEN it should succeed
  - [PASS] WHEN health check runs THEN kernel file watcher should not be affected
