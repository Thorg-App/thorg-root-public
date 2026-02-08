---
spec: "com.thorg.core.orchestration.events.impl.FileChangeListenerParallelWriteLoadTest"
status: PASSED
total: 2
passed: 2
failed: 0
skipped: 0
---

- GIVEN [200] notes
  - WHEN we write to all of them in parallel
    - [PASS] We should be able to search by the new content
  - [PASS] sanity check not searchable by reversed ID
