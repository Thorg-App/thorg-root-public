---
spec: "com.thorg.core.noteName.truncation.impl.WordAwareNoteNameTruncatorTest"
status: PASSED
total: 14
passed: 14
failed: 0
skipped: 0
---

- GIVEN a DefaultNoteNameTruncator
  - WHEN input is within size limit
    - [PASS] THEN should return original string unchanged
    - [PASS] THEN should return string when exactly at maxSize
  - WHEN input needs truncation
    - [PASS] THEN should handle very long first word
    - [PASS] THEN should handle very long last word
    - [PASS] THEN should truncate with word boundaries preserving start and end
  - WHEN testing edge cases
    - [PASS] THEN should handle single very long word
  - WHEN testing ellipsis edge cases
    - [PASS] THEN should avoid duplicate dots when left part ends with dots
    - [PASS] THEN should avoid duplicate dots when right part starts with dots
  - WHEN testing realistic note names
    - [PASS] THEN should handle camelCase note names
    - [PASS] THEN should handle complex mixed format
    - [PASS] THEN should handle hierarchical note names
    - [PASS] THEN should handle note names with numbers
  - WHEN testing validation edge cases
    - [PASS] THEN should reject empty string
    - [PASS] THEN should reject maxSize below minimum
