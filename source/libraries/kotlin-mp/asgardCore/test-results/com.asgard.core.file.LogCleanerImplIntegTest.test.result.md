---
spec: "com.asgard.core.file.LogCleanerImplIntegTest"
status: PASSED
total: 10
passed: 10
failed: 0
skipped: 0
---

- LogCleanerImplIntegTest
  - LogCleaner
    - [PASS] SHOULD NOT match invalid rotated log patterns
    - [PASS] SHOULD clean multiple directories
    - [PASS] SHOULD complete successfully with empty directory
    - [PASS] SHOULD delete old log files and keep recent ones
    - [PASS] SHOULD delete valid rotated log patterns .log.NUMBER
    - [PASS] SHOULD handle rotated log files with various numbers
    - [PASS] SHOULD not delete files in subdirectories
    - [PASS] SHOULD only delete files with target extensions
    - [PASS] SHOULD respect custom retention period
    - [PASS] SHOULD throw IllegalArgumentException for retentionDays <= 0
