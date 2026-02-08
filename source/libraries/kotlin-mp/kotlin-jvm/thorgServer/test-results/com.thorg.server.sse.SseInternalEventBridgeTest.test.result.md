---
spec: "com.thorg.server.sse.SseInternalEventBridgeTest"
status: PASSED
total: 6
passed: 6
failed: 0
skipped: 0
---

- SseInternalEventBridge
  - GIVEN FocusedNoteChangedEvent with ThorgWebview origin
    - WHEN event is emitted with ThorgWebview origin
      - [PASS] THEN NoteInFocusSseEvent is broadcast only to ThorgExtHost
      - [PASS] THEN ThorgMainWebview does NOT receive the event
  - GIVEN bridge is initialized
    - WHEN FocusedNoteChangedEvent with VscodeEditor origin is emitted
      - [PASS] THEN NoteInFocusSseEvent is broadcast only to ThorgMainWebview
      - [PASS] THEN ThorgExtHost does NOT receive the event
      - [PASS] THEN event ID uses correct stream name
    - WHEN cleanup is called
      - [PASS] THEN listener is unregistered from kernel
