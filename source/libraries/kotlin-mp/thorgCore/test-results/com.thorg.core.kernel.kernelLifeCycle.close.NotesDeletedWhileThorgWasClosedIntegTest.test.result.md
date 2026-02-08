---
spec: "com.thorg.core.kernel.kernelLifeCycle.close.NotesDeletedWhileThorgWasClosedIntegTest"
status: PASSED
total: 8
passed: 8
failed: 0
skipped: 0
---

- GIVEN running Thorg Kernel on new workspace
  - AND create note-1 and note-2 with UUID content
    - AND kernel is closed AND note-1 file is DELETED while kernel is closed
      - AND new kernel started on same workspace
        - validate note-1 is NOT present
          - [PASS] RawIndexAsserter asserts note-1 id is not present
          - [PASS] query for note-1 UUID returns no results
        - validate note-2 is still present
          - [PASS] RawIndexAsserter finds note-2 by id
          - [PASS] query for note-2 UUID returns results
    - Sanity-Check
      - [PASS] RawIndexAsserter finds note-1 by id
      - [PASS] RawIndexAsserter finds note-2 by id
      - [PASS] query note-1 UUID returns results
      - [PASS] query note-2 UUID returns results
