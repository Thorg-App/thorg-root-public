---
spec: "com.thorg.core.orchestration.events.data.FileChangeEventTest"
status: PASSED
total: 2
passed: 2
failed: 0
skipped: 0
---

- testing serialization
  - GIVEN a FileChangeEvent WHEN serialized to JSON
    - [PASS] Contains value from child class's constructor property
    - [PASS] Contains value from parent
