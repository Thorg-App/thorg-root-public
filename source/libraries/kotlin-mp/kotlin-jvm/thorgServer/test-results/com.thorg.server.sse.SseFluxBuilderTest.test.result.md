---
spec: "com.thorg.server.sse.SseFluxBuilderTest"
status: PASSED
total: 7
passed: 7
failed: 0
skipped: 0
---

- SseFluxBuilder
  - GIVEN an SseFluxBuilder with mock broadcaster
    - WHEN an error occurs in the stream
      - [PASS] THEN emits SseErrorEvent before completing
      - [PASS] THEN error event has valid event ID
      - [PASS] THEN handles null exception message
      - [PASS] THEN logs the error
    - WHEN an event is published to the broadcaster
      - [PASS] THEN subscriber receives the event mapped to Micronaut Event
    - WHEN stream is canceled by subscriber (e.g., client disconnect)
      - [PASS] THEN logs stream closed
  - GIVEN heartbeat configuration
    - [PASS] THEN HEARTBEAT_INTERVAL is 15 seconds
