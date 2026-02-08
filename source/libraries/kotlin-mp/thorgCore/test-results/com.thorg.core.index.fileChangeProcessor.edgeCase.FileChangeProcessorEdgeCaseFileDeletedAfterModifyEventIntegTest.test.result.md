---
spec: "com.thorg.core.index.fileChangeProcessor.edgeCase.FileChangeProcessorEdgeCaseFileDeletedAfterModifyEventIntegTest"
status: PASSED
total: 7
passed: 7
failed: 0
skipped: 0
---

- FileChangeProcessorEdgeCaseFileDeletedAfterModifyEventIntegTest
  - GIVEN one-note that we will focus on in this test
    - AND kernel has settled, (processed all events)
      - WHEN we block the background file processing.
        - AND send modify event
          - NOW that staging area has modify-event let's silently delete the file
            - FINALLY let's unblock the snail, and allow processing to occur.
              - [PASS] log lines should have expected statement
              - [PASS] the note should NOT be in index anymore
            - [PASS] clear log lines prior to release
            - [PASS] sanity check that no new events are in event system, as we should have not generated any with silent deletion
            - [PASS] validate that staging area still has the modify event for our note in it
          - [PASS] Wait for staging area to receive the event.
          - [PASS] validate that staging area has the modify event for our note in it
