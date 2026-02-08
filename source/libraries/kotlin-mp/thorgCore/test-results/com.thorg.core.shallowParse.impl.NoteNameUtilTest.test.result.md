---
spec: "com.thorg.core.shallowParse.impl.NoteNameUtilTest"
status: PASSED
total: 12
passed: 12
failed: 0
skipped: 0
---

- extractDefaultTitle
  - [PASS] should return the default title for a multi-word note name
  - [PASS] should return the default title for a single-word note name
- extractLastPartOfNoteName() tests
  - [PASS] should return the last part of a note name
  - [PASS] should return the last part of a note name when there is no parent note
- extractParentNoteName
  - [PASS] should return last part of note name if lowercase
  - [PASS] should return null if there is no . in the name
- searchStringToNoteName
  - [PASS] should not change already-dashed input
  - [PASS] should produce multiple dashes for multiple consecutive spaces
  - [PASS] should replace spaces with dashes
  - [PASS] should return empty string for empty input
  - [PASS] should return single word unchanged
  - [PASS] should trim leading and trailing spaces before replacing
