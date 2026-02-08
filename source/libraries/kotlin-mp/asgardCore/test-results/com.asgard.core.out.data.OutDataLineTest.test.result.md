---
spec: "com.asgard.core.out.data.OutDataLineTest"
status: PASSED
total: 10
passed: 10
failed: 0
skipped: 0
---

- OutDataLine.compareTo
  - edge cases
    - [PASS] should handle identical objects
    - [PASS] should handle very large sequence number differences
    - [PASS] should maintain transitivity property
  - non-zero comparison for different objects with same timestamps
    - [PASS] should maintain consistent ordering for multiple sequence numbers
    - [PASS] should never return 0 for different objects with same timestamp but different sequence numbers
  - sequence number comparison when timestamps are equal
    - [PASS] should compare backend sequence numbers correctly (2)
    - [PASS] should compare backend sequence numbers when timestamps are equal
  - timestamp comparison
    - [PASS] should return negative when this timestamp is earlier
    - [PASS] should return positive when this timestamp is later
    - [PASS] should return zero when timestamps are exactly equal and same sequence number
