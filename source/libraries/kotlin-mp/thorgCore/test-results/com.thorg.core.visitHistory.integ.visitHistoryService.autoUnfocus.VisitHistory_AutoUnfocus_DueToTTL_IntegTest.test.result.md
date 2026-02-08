---
spec: "com.thorg.core.visitHistory.integ.visitHistoryService.autoUnfocus.VisitHistory_AutoUnfocus_DueToTTL_IntegTest"
status: PASSED
total: 2
passed: 2
failed: 0
skipped: 0
---

- VisitHistory_AutoUnfocus_DueToTTL_IntegTest
  - Auto unfocus due to idle (TTL timer)
    - GIVEN a note that is focused
      - WHEN we focus the note and wait for TTL to expire
        - [PASS] THEN the note should be auto-unfocused after TTL expires
    - GIVEN a note that is focused and then manually unfocused
      - WHEN we focus then quickly unfocus before TTL expires
        - [PASS] THEN there should be exactly 1 pair (no additional auto-unfocus)
