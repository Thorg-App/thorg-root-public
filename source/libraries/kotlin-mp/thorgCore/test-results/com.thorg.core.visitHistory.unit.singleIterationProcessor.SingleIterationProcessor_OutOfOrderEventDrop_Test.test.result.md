---
spec: "com.thorg.core.visitHistory.unit.singleIterationProcessor.SingleIterationProcessor_OutOfOrderEventDrop_Test"
status: PASSED
total: 7
passed: 7
failed: 0
skipped: 0
---

- ANTI-BUG: Out-of-order event detection
  - GIVEN events enqueued but not yet processed
    - [PASS] ANTI-BUG: SHOULD reject FOCUS@150 as out-of-order (but doesn't)
    - [PASS] SHOULD have both events in buffer (not yet processed)
  - GIVEN multiple out-of-order events before processing
    - [PASS] ANTI-BUG: SHOULD reject both out-of-order events (but doesn't)
  - GIVEN out-of-order UNFOCUS event arrives before processing
    - [PASS] ANTI-BUG: SHOULD reject out-of-order UNFOCUS@150 (but doesn't)
  - GIVEN out-of-order event arrives after processing earlier events
    - [PASS] SHOULD correctly reject FOCUS@150 (timestamp < lastProcessedTimestamp=200)
    - [PASS] SHOULD have processed events and updated lastProcessedTimestamp
  - GIVEN rapid event stream with interleaved out-of-order events
    - [PASS] ANTI-BUG: SHOULD reject FOCUS@200 as out-of-order (but doesn't)
