---
spec: "com.asgard.testTools.processRunner.ProcessRunnerImplUnixyIntegTest"
status: PASSED
total: 7
passed: 7
failed: 0
skipped: 0
---

- ShellRunnerImplIntegTest
  - runCommand
    - [PASS] HAPPY CASE: should run command
    - [PASS] Unhappy Case: command does not exist THEN should throw exception
  - runShellCommandV2
    - [PASS] HAPPY CASE: should capture stderr output
    - [PASS] HAPPY CASE: should run command and return structured result
    - [PASS] Unhappy Case: command does not exist THEN should throw exception
    - [PASS] Unhappy Case: non-zero exit code THEN should throw exception with full result
    - [PASS] Unhappy Case: timeout exceeded THEN should throw exception with partial result
