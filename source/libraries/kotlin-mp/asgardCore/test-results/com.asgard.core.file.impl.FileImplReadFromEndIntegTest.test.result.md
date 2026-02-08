---
spec: "com.asgard.core.file.impl.FileImplReadFromEndIntegTest"
status: PASSED
total: 7
passed: 7
failed: 0
skipped: 0
---

- readFromEnd
  - [PASS] GIVEN empty file WHEN reading from end THEN no lines are read
  - [PASS] GIVEN file that does not exist WHEN reading from end THEN throws exception
  - [PASS] GIVEN file with lines WHEN consumer always returns true THEN reads all lines
  - [PASS] GIVEN file with lines WHEN consumer returns false THEN stops reading
  - [PASS] GIVEN file with platform-specific line separators WHEN reading from end THEN handles System.lineSeparator correctly
  - [PASS] GIVEN large file WHEN reading last 10 lines THEN is much faster than reading entire file
  - [PASS] GIVEN single line file WHEN reading from end THEN reads single line
