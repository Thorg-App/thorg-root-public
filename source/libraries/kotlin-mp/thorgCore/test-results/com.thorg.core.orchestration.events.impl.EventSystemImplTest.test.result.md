---
spec: "com.thorg.core.orchestration.events.impl.EventSystemImplTest"
status: PASSED
total: 8
passed: 8
failed: 0
skipped: 0
---

- GIVEN event system with multiple event listeners registered
  - WHEN an event is fired
    - [PASS] Notify all listeners for that event type (A)
    - [PASS] dont notify listeners of other event type
  - WHEN event is fired with payload
    - [PASS] Notify all listeners for that event type (B)
    - [PASS] Pass the payload to the listeners by checking the value from the event
- GIVEN event system with one event listener throwing an ERROR and another happy listener
  - WHEN an event is fired
    - [PASS] Happy listener is notified even though error listener threw
- GIVEN single event listener listening to two different events
  - [PASS] fires a single time when first EventType emitted
  - [PASS] fires a single time when second EventType emitted
- WHEN unregistered
  - [PASS] Do no receive events
