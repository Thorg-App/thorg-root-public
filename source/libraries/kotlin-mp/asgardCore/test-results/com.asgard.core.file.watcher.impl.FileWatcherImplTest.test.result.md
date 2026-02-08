---
spec: "com.asgard.core.file.watcher.impl.FileWatcherImplTest"
status: PASSED
total: 7
passed: 7
failed: 0
skipped: 0
---

- addNewDirectoriesAndStartWatching
  - [PASS] should add new directories and start watching
- addToWatchedDirectories
  - [PASS] should add directories to watched list
- mapKfsEventToAsgardEvent
  - [PASS] should map KfsEvent.Create to FileWatcherEventType.FileCreated
  - [PASS] should map KfsEvent.Delete to FileWatcherEventType.FileDeleted
  - [PASS] should map KfsEvent.Modify to FileWatcherEventType.FileModified
- removeFromWatchedDirectories
  - [PASS] should remove directories from watched list
- stopWatching
  - [PASS] should stop watching and close the watcher
