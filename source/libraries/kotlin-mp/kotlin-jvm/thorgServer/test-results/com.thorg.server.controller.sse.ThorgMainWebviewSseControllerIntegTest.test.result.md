---
spec: "com.thorg.server.controller.sse.ThorgMainWebviewSseControllerIntegTest"
status: PASSED
total: 6
passed: 6
failed: 0
skipped: 0
---

- ThorgMainWebviewSseController
  - GIVEN SseEventBroadcaster is available
    - [PASS] THEN broadcaster is registered as singleton
  - GIVEN URL constants are defined
    - [PASS] THEN ThorgExtHost path is /vsc/sse/per-view/thorg-ext-host
    - [PASS] THEN ThorgMainWebview path is /vsc/sse/per-view/thorg-main-webview
  - GIVEN a subscriber to ThorgMainWebview stream
    - WHEN FocusedNoteChangedEvent with VscodeEditor origin is emitted via kernel
      - [PASS] THEN subscriber receives NoteInFocusSseEvent
  - GIVEN controllers are registered in Micronaut context
    - [PASS] THEN ThorgExtHostSseController is available
    - [PASS] THEN ThorgMainWebviewSseController is available
