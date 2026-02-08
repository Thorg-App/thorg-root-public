---
spec: "com.asgard.core.context.RequestIdTest"
status: PASSED
total: 8
passed: 8
failed: 0
skipped: 0
---

- RequestId serialization
  - [PASS] deserializes from simple string format
  - [PASS] round-trip serialization preserves value
  - [PASS] serializes to simple string format
- getCurrentRequestId
  - [PASS] returns RequestId object when set in context
  - [PASS] returns null outside context block
  - [PASS] returns null when not set
- getCurrentRequestIdAsString
  - [PASS] returns id string when set in context
  - [PASS] returns null when not set
