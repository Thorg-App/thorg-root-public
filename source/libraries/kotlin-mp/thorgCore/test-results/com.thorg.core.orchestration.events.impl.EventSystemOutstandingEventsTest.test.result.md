---
spec: "com.thorg.core.orchestration.events.impl.EventSystemOutstandingEventsTest"
status: PASSED
total: 5
passed: 5
failed: 0
skipped: 0
---

- GIVEN an EventSystem with event listeners
  - WHEN an EventListener reports it has outstanding events
    - [PASS] THEN areThereOutstandingEvents returns true
  - WHEN events are added to the channel but not yet processed
    - [PASS] THEN areThereOutstandingEvents returns true
  - WHEN events are being processed
    - [PASS] THEN areThereOutstandingEvents returns true until processing completes
  - WHEN no event listeners have outstanding events
    - [PASS] THEN areThereOutstandingEvents returns false
  - WHEN the event system is closed
    - [PASS] THEN it waits for all outstanding events to be processed
