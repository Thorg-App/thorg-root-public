---
spec: "com.asgard.core.extensions.StringExtensionsKtTest"
status: PASSED
total: 16
passed: 16
failed: 0
skipped: 0
---

- containsNewLine
  - [PASS] When contains new line
  - [PASS] When does not contain new line
- isAlphanumericAllowUnderscoreDash
  - [PASS] should handle an empty string
  - [PASS] should return false for strings with spaces
  - [PASS] should return false for strings with special characters
  - [PASS] should return true for alphanumeric strings with underscores and dashes
- isLowerCase
  - [PASS] should return false for an empty string
  - [PASS] should return false for strings with uppercase letters
  - [PASS] should return true for a string with only lowercase special characters
  - [PASS] should return true for strings in all lowercase
- splitLines
  - [PASS] should handle an empty string
  - [PASS] should handle string ending with Windows line ending
  - [PASS] should return a single element list when no newline is present
  - [PASS] should split a string into lines
  - [PASS] should split a string with Windows line endings (CRLF)
  - [PASS] should split a string with mixed line endings (LF and CRLF)
