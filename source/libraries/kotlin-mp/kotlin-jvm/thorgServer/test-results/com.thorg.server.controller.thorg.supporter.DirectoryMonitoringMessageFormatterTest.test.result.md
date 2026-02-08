---
spec: "com.thorg.server.controller.thorg.supporter.DirectoryMonitoringMessageFormatterTest"
status: PASSED
total: 8
passed: 8
failed: 0
skipped: 0
---

- formatResponse
  - OS-specific formatting
    - [PASS] formats response for JVM_NON_MOBILE runtime
  - failure messages
    - [PASS] creates failure message with cross mark
    - [PASS] handles null error message gracefully
    - [PASS] includes doc links in failure message
  - response structure
    - [PASS] has required fields
    - [PASS] produces user-friendly message
  - success messages
    - [PASS] creates success message with check mark
    - [PASS] includes duration in success message
