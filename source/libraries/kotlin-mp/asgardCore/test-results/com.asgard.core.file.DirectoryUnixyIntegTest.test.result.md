---
spec: "com.asgard.core.file.DirectoryUnixyIntegTest"
status: PASSED
total: 3
passed: 3
failed: 0
skipped: 0
---

- DirectoryUnixyIntegTest
  - directory() produced object should be Set friendly
    - [PASS] SHOULD contain equals and hashcode
    - [PASS] SHOULD get de-duped when used with SET
  - directory() with filePath
    - [PASS] should return a Directory
