---
spec: "com.thorg.core.data.environment.directories.HomeThorgDirectoryGitIgnoreIntegTest"
status: PASSED
total: 8
passed: 8
failed: 0
skipped: 0
---

- GIVEN a HomeThorgDirectory instance
  - WHEN DIR_NAME constant is used
    - [PASS] THEN it should match the actual directory name
  - WHEN ensureDirectoriesExist is called through ensureGitIgnoreConfigured
    - [PASS] THEN it should create parent and child directories
  - WHEN ensureGitIgnoreConfigured is called
    - [PASS] THEN it should be idempotent (multiple calls don't duplicate entries)
    - [PASS] THEN it should create .gitignore file with the not-under-scm entry
    - [PASS] THEN it should create the directory structure if it doesn't exist
    - [PASS] THEN it should use trailing slash pattern (directory pattern, not file pattern)
    - [PASS] THEN it should work when .gitignore already exists with other entries
    - [PASS] THEN it should work when directories already exist
