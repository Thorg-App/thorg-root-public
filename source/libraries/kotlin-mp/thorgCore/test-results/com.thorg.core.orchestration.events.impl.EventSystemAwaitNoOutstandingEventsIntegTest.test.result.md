---
spec: "com.thorg.core.orchestration.events.impl.EventSystemAwaitNoOutstandingEventsIntegTest"
status: PASSED
total: 3
passed: 3
failed: 0
skipped: 0
---

- EventSystemAwaitNoOutstandingEventsIntegTest
  - GIVEN created new note
    - WHEN we block background processing, and we delete the note
      - [PASS] Sanity check that there are no outstanding events to start
      - [PASS] THEN there is one outstanding file event
      - [PASS] THEN waiting for kernel to stabilize for a second should timeout
