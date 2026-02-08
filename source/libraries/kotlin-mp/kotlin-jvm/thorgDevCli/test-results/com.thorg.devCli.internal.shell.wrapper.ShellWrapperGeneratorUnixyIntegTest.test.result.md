---
spec: "com.thorg.devCli.internal.shell.wrapper.ShellWrapperGeneratorUnixyIntegTest"
status: PASSED
total: 5
passed: 5
failed: 0
skipped: 0
---

- ShellWrapperGeneratorUnixyIntegTest
  - GIVEN a ShellWrapperGenerator
    - WHEN formatting wrapper functions
      - [PASS] THEN should generate correct bash function
    - WHEN generating Kotlin class names
      - [PASS] THEN should handle nested directories
      - [PASS] THEN should handle simple file names
    - WHEN generating function names
      - [PASS] THEN should handle nested directories
      - [PASS] THEN should handle simple file names
