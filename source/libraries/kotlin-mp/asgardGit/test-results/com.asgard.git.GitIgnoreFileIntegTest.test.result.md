---
spec: "com.asgard.git.GitIgnoreFileIntegTest"
status: PASSED
total: 9
passed: 9
failed: 0
skipped: 0
---

- GIVEN a GitIgnoreFile instance associated with a directory
  - WHEN ensureEntryExists is called and .gitignore does not exist
    - [PASS] THEN it should create the file with just the entry if no comment is provided
    - [PASS] THEN it should create the file with the entry and the comment if provided
  - WHEN ensureEntryExists is called and .gitignore exists and already contains the entry
    - [PASS] THEN it should not add the entry if the entry string is contained within another existing line (due to simple 'contains' check)
    - [PASS] THEN it should not modify the file if the entry appears multiple times
    - [PASS] THEN it should not modify the file if the exact entry exists
  - WHEN ensureEntryExists is called and .gitignore exists but lacks the specific entry
    - [PASS] THEN it should append the entry after adding a newline if the existing file doesn't end with one
    - [PASS] THEN it should append the entry to a non-empty file on a new line (after adding another newline)
    - [PASS] THEN it should append the entry to an initially empty file
  - WHEN ensureEntryExists is called with edge cases
    - [PASS] THEN it should handle an empty entry string
