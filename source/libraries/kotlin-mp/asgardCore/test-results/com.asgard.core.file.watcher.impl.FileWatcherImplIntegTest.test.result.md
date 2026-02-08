---
spec: "com.asgard.core.file.watcher.impl.FileWatcherImplIntegTest"
status: PASSED
total: 3
passed: 3
failed: 0
skipped: 0
---

- GIVEN directory that is monitored by [class com.asgard.core.file.watcher.impl.DirectoryWatcherFileWatcherImpl] file watcher
  - [PASS] WHEN adding a file to the directory THEN the file watcher should detect the file
  - [PASS] WHEN detecting modification to a pre-existing file THEN should detect it
  - WHEN watcher is closed.
    - [PASS] THEN should NOT have events for the newly created file
