---
spec: "com.thorg.core.visitHistory.integ.visitHistoryService.eventEmission.VisitHistory_FocusedNoteChangedEvent_BetweenNotes_IntegTest"
status: PASSED
total: 3
passed: 3
failed: 0
skipped: 0
---

- VisitHistory_FocusedNoteChangedEvent_BetweenNotes_IntegTest
  - FocusedNoteChangedEvent emission on note switch
    - GIVEN two notes and a test listener for FocusedNoteChangedEvent
      - AND note1 is focused
        - WHEN note2 is focused (without unfocusing note1)
          - [PASS] THEN first event should have previousNoteId=null and newNoteId=note1
          - [PASS] THEN second event should have previousNoteId=note1 and newNoteId=note2
          - [PASS] THEN two FocusedNoteChangedEvent events should be emitted
