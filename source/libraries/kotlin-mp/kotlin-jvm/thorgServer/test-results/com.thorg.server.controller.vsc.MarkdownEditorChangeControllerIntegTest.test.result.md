---
spec: "com.thorg.server.controller.vsc.MarkdownEditorChangeControllerIntegTest"
status: PASSED
total: 8
passed: 8
failed: 0
skipped: 0
---

- MarkdownEditorChangeController
  - GIVEN URL constants are defined
    - [PASS] THEN ActiveMarkdownEditor base path follows expected pattern
    - [PASS] THEN CHANGE_FROM_NATIVE suffix follows expected pattern
    - [PASS] THEN CHANGE_FROM_WEBVIEW suffix follows expected pattern
  - GIVEN a file path outside any registered vault
    - WHEN POST to change-from-native endpoint with valid frontmatter
      - [PASS] THEN returns response with validation_error status
  - GIVEN a subscriber to ThorgMainWebview stream
    - WHEN MarkdownContentChangedEvent with NativeEditor origin is emitted via kernel
      - [PASS] THEN subscriber receives MarkdownContentChangedSseEvent
  - GIVEN a valid note file exists in the workspace
    - WHEN POST to change-from-native endpoint
      - [PASS] THEN returns successful response
  - GIVEN controller is registered in Micronaut context
    - [PASS] THEN MarkdownContentChangedSseTranslator is available
    - [PASS] THEN MarkdownEditorChangeController is available
