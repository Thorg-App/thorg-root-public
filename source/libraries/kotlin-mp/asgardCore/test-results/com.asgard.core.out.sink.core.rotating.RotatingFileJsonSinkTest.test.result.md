---
spec: "com.asgard.core.out.sink.core.rotating.RotatingFileJsonSinkTest"
status: PASSED
total: 10
passed: 10
failed: 0
skipped: 0
---

- RotatingFileJsonSink
  - batch logging
    - [PASS] handles batch of logs spanning multiple dates
  - content format
    - [PASS] writes logs as JSON lines
  - date-based rotation
    - [PASS] handles multiple logs for same date in single file
    - [PASS] rotates to new file when date changes
  - dependency injection
    - [PASS] accepts RotatingFilePathProvider instance via constructor
  - directory creation
    - [PASS] creates log directory if it doesn't exist
  - file naming
    - [PASS] creates file with correct date-based name
    - [PASS] uses custom file prefix
  - state management
    - [PASS] tracks current file and date correctly
  - timezone handling
    - [PASS] uses UTC timezone for date determination
