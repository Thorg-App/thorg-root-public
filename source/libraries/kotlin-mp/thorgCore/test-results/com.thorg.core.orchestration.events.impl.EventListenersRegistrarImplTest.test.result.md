---
spec: "com.thorg.core.orchestration.events.impl.EventListenersRegistrarImplTest"
status: PASSED
total: 7
passed: 7
failed: 0
skipped: 0
---

- getListenersFor
  - [PASS] should include listeners registered for EventType.All
  - [PASS] should return an empty list when no listeners are registered
  - [PASS] should return registered listeners for a specific event type
- registerDeduping
  - [PASS] should add a listener if not already registered
  - [PASS] should not add duplicate listeners
- unregisterAll
  - [PASS] should remove all registered listeners
- unregisterEventListener
  - [PASS] should remove a specific listener
