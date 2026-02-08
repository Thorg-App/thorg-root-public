---
spec: "com.thorg.core.kernel.kernelLifeCycle.close.NotesUpdatedWhileThorgWasClosedIntegTest"
status: PASSED
total: 5
passed: 5
failed: 0
skipped: 0
---

- GIVEN running Thorg Kernel on new workspace
  - AND create note-1 with UUID-1 content
    - AND kernel is closed AND note-1 file is UPDATED with UUID-2 while kernel is closed
      - AND new kernel started on same workspace
        - validate note-1 is present and contains both UUIDs
          - [PASS] RawIndexAsserter finds note-1 by id
          - [PASS] query for note-1 UUID-1 returns results
          - [PASS] query for note-1 UUID-2 returns results
    - Sanity-Check
      - [PASS] RawIndexAsserter finds note-1 by id
      - [PASS] query note-1 UUID-1 returns results
