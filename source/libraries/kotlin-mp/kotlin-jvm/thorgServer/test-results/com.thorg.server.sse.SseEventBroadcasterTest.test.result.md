---
spec: "com.thorg.server.sse.SseEventBroadcasterTest"
status: PASSED
total: 5
passed: 5
failed: 0
skipped: 0
---

- SseEventBroadcaster
  - GIVEN broadcaster with no subscribers
    - [PASS] WHEN broadcast THEN no warning is logged (expected condition)
  - GIVEN concurrent broadcasts
    - [PASS] THEN broadcasts complete without error
  - GIVEN multiple subscribers to the same stream
    - WHEN broadcast to that stream
      - [PASS] THEN all subscribers receive the event
  - GIVEN one subscriber to a stream
    - WHEN broadcast to that stream
      - [PASS] THEN subscriber receives event
  - GIVEN subscribers to different streams
    - WHEN broadcast to one stream
      - [PASS] THEN only that stream's subscribers receive event
