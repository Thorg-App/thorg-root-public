---
spec: "com.thorg.core.index.fileChangeProcessor.FileChangeStagingAreaTest"
status: PASSED
total: 8
passed: 8
failed: 0
skipped: 0
---

- FileChangeStagingArea - basic usage
  - GIVEN a flush has occurred
    - [PASS] THEN fileChangeOutstandingEventsCounter still has event
    - [PASS] THEN subsequent flush is empty
  - [PASS] GIVEN a single create event, WHEN flush, THEN returns in toIndex with TO_INDEX intent
  - [PASS] GIVEN a single delete event, WHEN flush, THEN returns in toDeindex with TO_DEINDEX intent
  - [PASS] GIVEN multiple events for different files, WHEN flush, THEN each file's event is returned
  - [PASS] GIVEN multiple events for the same file path, THEN only the latest event is retained
  - [PASS] GIVEN multiple events per multiple files latest ones are retained
  - [PASS] GIVEN no events, WHEN flush, THEN empty lists
