---
spec: "com.thorg.server.sse.SseEventIdFactoryTest"
status: PASSED
total: 7
passed: 7
failed: 0
skipped: 0
---

- SseEventIdFactory
  - GIVEN a factory with fixed serverStartTimeMillis
    - WHEN nextId is called for different streams
      - [PASS] THEN each stream has independent counters
      - [PASS] THEN streamName differs between streams
    - WHEN nextId is called for the same stream
      - [PASS] THEN IDs are sequential
      - [PASS] THEN serverStartTimeMillis is consistent
      - [PASS] THEN streamName matches the stream ID name
  - GIVEN concurrent access from multiple threads
    - [PASS] THEN no duplicate sequence numbers are generated
  - GIVEN factory with default serverStartTimeMillis
    - [PASS] THEN serverStartTimeMillis is approximately current time
