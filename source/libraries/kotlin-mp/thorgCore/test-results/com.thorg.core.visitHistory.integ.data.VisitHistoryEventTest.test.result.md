---
spec: "com.thorg.core.visitHistory.integ.data.VisitHistoryEventTest"
status: PASSED
total: 33
passed: 33
failed: 0
skipped: 0
---

- Additional edge cases
  - [PASS] should be case sensitive for action types
  - [PASS] should handle timestamp with leading zeros in deserialization
  - [PASS] should handle very large valid timestamps
- Edge case timestamps
  - [PASS] should handle single digit timestamp
  - [PASS] should serialize and deserialize timestamp ending with zeros
  - [PASS] should serialize and deserialize timestamp with many zeros (1110000)
- Focus and Unfocus event specifics
  - [PASS] should correctly deserialize Focus event from string
  - [PASS] should correctly deserialize Unfocus event from string
  - [PASS] should correctly serialize Focus event
  - [PASS] should correctly serialize Unfocus event
- Happy path serialization and deserialization
  - [PASS] should handle maximum timestamp
  - [PASS] should handle zero timestamp
  - [PASS] should serialize and deserialize FOCUS event correctly
  - [PASS] should serialize and deserialize UNFOCUS event correctly
- Invalid format deserialization should throw DeserializationException
  - [PASS] should throw when action type has extra characters
  - [PASS] should throw when action type is invalid
  - [PASS] should throw when action type is lowercase
  - [PASS] should throw when action type is missing
  - [PASS] should throw when colon separator is missing
  - [PASS] should throw when input contains newlines
  - [PASS] should throw when input contains only whitespace
  - [PASS] should throw when input contains tabs
  - [PASS] should throw when input has leading/trailing whitespace
  - [PASS] should throw when input is empty string
  - [PASS] should throw when only colon is provided
  - [PASS] should throw when there are multiple colons
  - [PASS] should throw when there is extra content after timestamp
  - [PASS] should throw when timestamp contains letters mixed with numbers
  - [PASS] should throw when timestamp exceeds Long.MAX_VALUE
  - [PASS] should throw when timestamp has decimal point
  - [PASS] should throw when timestamp is invalid (not a number)
  - [PASS] should throw when timestamp is missing
  - [PASS] should throw when timestamp is negative
