---
spec: "com.asgard.core.file.DirectoryFileUnixyIntegTest"
status: PASSED
total: 9
passed: 9
failed: 0
skipped: 0
---

- DirectoryFileTest
  - WHEN directory file with nested relative path
    - [PASS] THEN asFile resolves nested path correctly
    - [PASS] THEN relativePath preserves nested path
  - WHEN valid directory file
    - [PASS] THEN asFile resolves as expected
    - [PASS] THEN directory is correct
    - [PASS] THEN relativePath is correct
  - data class behavior
    - [PASS] WHEN two DirectoryFile instances have different directories THEN they are not equal
    - [PASS] WHEN two DirectoryFile instances have different relativePath THEN they are not equal
    - [PASS] WHEN two DirectoryFile instances have same directory and relativePath THEN they are equal
    - [PASS] WHEN two equal DirectoryFile instances THEN hashCodes are equal
