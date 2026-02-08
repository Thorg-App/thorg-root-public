---
spec: "com.thorg.core.orchestration.events.data.EventTest"
status: PASSED
total: 6
passed: 6
failed: 0
skipped: 0
---

- eventSequenceNum tests
  - [PASS] EventSequenceNum comparison works correctly
  - [PASS] Serializes as simple Long primitive (not as object wrapper)
  - [PASS] creation id should be sequentially incremented
- hierarchy tests
  - [PASS] Validate that all children of Event have @Serializable annotation
- testing serialization
  - GIVEN a UnitTestEvent WHEN serialized to JSON
    - [PASS] Contains value from child class's constructor property
    - [PASS] Contains value from parent
