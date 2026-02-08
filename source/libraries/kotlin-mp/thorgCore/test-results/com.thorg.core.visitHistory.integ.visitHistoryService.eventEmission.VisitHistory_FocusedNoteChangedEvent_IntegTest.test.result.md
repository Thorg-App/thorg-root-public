---
spec: "com.thorg.core.visitHistory.integ.visitHistoryService.eventEmission.VisitHistory_FocusedNoteChangedEvent_IntegTest"
status: PASSED
total: 1
passed: 1
failed: 0
skipped: 0
---

- VisitHistory_FocusedNoteChangedEvent_IntegTest
  - FocusedNoteChangedEvent emission
    - GIVEN a test listener for FocusedNoteChangedEvent
      - WHEN focusing on a note from no note
        - [PASS] THEN FocusedNoteChangedEvent should be emitted with previousNoteId=null
