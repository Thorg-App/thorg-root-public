---
spec: "com.asgard.core.file.watcher.impl.DirectoryWatcherFileWatcherImplLoadTest"
status: PASSED
total: 3
passed: 3
failed: 0
skipped: 0
---

- GIVEN directory that is monitored by file watcher
  - [PASS] WHEN adding batch of howManyFiles=[1000] THEN file watcher should detect all files under 6s
  - [PASS] WHEN adding batch of howManyFiles=[100] THEN file watcher should detect all files under 2s
  - [PASS] WHEN adding batch of howManyFiles=[500] THEN file watcher should detect all files under 2s
