---
spec: "com.thorg.core.visitHistory.unit.recentlyCreatedNoteTracker.RecentlyCreatedNoteTrackerImplTest"
status: PASSED
total: 7
passed: 7
failed: 0
skipped: 0
---

- RecentlyCreatedNoteTrackerImpl
  - GIVEN a tracker tracking multiple notes
    - WHEN multiple notes are recorded
      - [PASS] THEN non-recorded notes should NOT be recently created
      - [PASS] THEN recorded notes should be recently created
  - GIVEN a tracker with 100ms TTL
    - WHEN a note is recorded as created
      - [PASS] THEN it should be reported as recently created immediately
    - WHEN checking a note that was never recorded
      - [PASS] THEN it should NOT be reported as recently created
  - GIVEN a tracker with 50ms TTL
    - WHEN a note is recorded and we wait for TTL to expire
      - [PASS] THEN it should no longer be reported as recently created
  - GIVEN the default factory method
    - [PASS] THEN it should use the default 5 second TTL
    - WHEN a note is recorded
      - [PASS] THEN it should be recently created immediately
