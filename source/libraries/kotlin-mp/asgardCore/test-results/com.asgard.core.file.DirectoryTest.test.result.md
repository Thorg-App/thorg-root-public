---
spec: "com.asgard.core.file.DirectoryTest"
status: PASSED
total: 6
passed: 6
failed: 0
skipped: 0
---

- Companion Object
  - home()
    - [PASS] THEN it should be home directory using System.getProperty("user.home")
    - [PASS] THEN returns a directory that exists
    - [PASS] THEN returns a non-empty path
  - workingDir()
    - [PASS] THEN it should be working directory using System.getProperty("user.dir")
    - [PASS] THEN returns a directory that exists
    - [PASS] THEN returns a non-empty path
