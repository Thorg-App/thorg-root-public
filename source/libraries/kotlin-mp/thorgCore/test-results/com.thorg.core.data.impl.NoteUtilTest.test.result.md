---
spec: "com.thorg.core.data.impl.NoteUtilTest"
status: PASSED
total: 14
passed: 14
failed: 0
skipped: 0
---

- doesNoteMatchFilePath
  - [PASS] SHOULD return false WHEN both note name and vault do not match
  - [PASS] SHOULD return false WHEN note name does not match
  - [PASS] SHOULD return false WHEN vault directory does not match
  - [PASS] SHOULD return true WHEN note name and vault directory match
  - [PASS] SHOULD return true WHEN note name matches case-insensitively
- extractLowercaseFileNameWithoutExtensionFromPath
  - [PASS] SHOULD extract lowercase file name without extension
  - [PASS] SHOULD handle file names with multiple dots
  - [PASS] SHOULD throw when path does not end with .md
- extractLowercaseNoteName
  - [PASS] SHOULD extract lowercase note name from file path
  - [PASS] SHOULD handle note names with dots
- extractNoteNameFromFilePath
  - [PASS] SHOULD extract note name from file path
  - [PASS] SHOULD handle note names with dots
  - [PASS] SHOULD preserve original case
  - [PASS] SHOULD throw when file does not have .md extension
