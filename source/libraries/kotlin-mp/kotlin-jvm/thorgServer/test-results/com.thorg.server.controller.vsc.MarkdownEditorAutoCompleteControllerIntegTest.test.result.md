---
spec: "com.thorg.server.controller.vsc.MarkdownEditorAutoCompleteControllerIntegTest"
status: PASSED
total: 5
passed: 5
failed: 0
skipped: 0
---

- MarkdownEditorAutoCompleteController
  - GIVEN URL constants are defined
    - [PASS] THEN AUTO_COMPLETE suffix follows expected pattern
    - [PASS] THEN full endpoint path is correct
  - GIVEN controller is registered in Micronaut context
    - [PASS] THEN MarkdownEditorAutoCompleteController is available
  - GIVEN notes exist in workspace
    - WHEN POST to auto-complete endpoint with matching query
      - [PASS] THEN returns successful response with items
  - GIVEN test notes in workspace have expected fields
    - [PASS] THEN response contains expected fields when querying by test note name
