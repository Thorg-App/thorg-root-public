---
spec: "com.thorg.core.visitHistory.integ.visitHistoryService.autoUnfocus.VisitHistory_FocusEventsKeepFocusAlive_IntegTest"
status: PASSED
total: 2
passed: 2
failed: 0
skipped: 0
---

- VisitHistory_FocusEventsKeepFocusAlive_IntegTest
  - GIVEN a note with multiple rapid FOCUS events (TTL reset)
    - WHEN we send multiple FOCUS events that reset the timer
      - And then we wait out multiple of extra delays
        - [PASS] we should still have just 1 pair, no new ones
      - [PASS] THEN the note should be auto-unfocused after the final TTL expires
