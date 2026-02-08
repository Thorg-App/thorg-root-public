---
spec: "com.thorg.core.noteName.truncation.impl.SimpleNoteNameTruncatorTest"
status: PASSED
total: 12
passed: 12
failed: 0
skipped: 0
---

- SimpleNoteNameTruncator
  - truncate
    - [PASS] should handle case where beginning percentage results in 0 chars
    - [PASS] should handle case where end percentage results in 0 chars
    - [PASS] should handle exact boundary case
    - [PASS] should handle percentage edge case (0% beginning, 100% end)
    - [PASS] should handle percentage edge case (100% beginning, 0% end)
    - [PASS] should handle unicode characters correctly
    - [PASS] should return original string when it fits within maxSize
    - [PASS] should throw when input is empty
    - [PASS] should throw when maxSize is below minimum
    - [PASS] should truncate with custom config (50% beginning, 50% end)
    - [PASS] should truncate with custom config (75% beginning, 25% end)
    - [PASS] should truncate with default config (25% beginning, 75% end)
