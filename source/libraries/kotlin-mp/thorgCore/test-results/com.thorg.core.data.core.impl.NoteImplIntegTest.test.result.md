---
spec: "com.thorg.core.data.core.impl.NoteImplIntegTest"
status: PASSED
total: 4
passed: 4
failed: 0
skipped: 0
---

- NoteImplIntegTest
  - WHEN note serialized is serialized with Val
    - [PASS] should NOT contain content
    - [PASS] should contain id
    - [PASS] should contain name
    - [PASS] should contain vault name
