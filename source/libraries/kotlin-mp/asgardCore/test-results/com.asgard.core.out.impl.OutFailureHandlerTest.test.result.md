---
spec: "com.asgard.core.out.impl.OutFailureHandlerTest"
status: PASSED
total: 11
passed: 11
failed: 0
skipped: 0
---

- OutFailureHandler
  - edge cases and error scenarios
    - [PASS] should handle OutDataLine with many values
    - [PASS] should handle concurrent calls safely
    - [PASS] should handle null exception messages
    - [PASS] should handle very large exception stack traces
    - [PASS] should use system.printToError when backup file write also fails
  - failureToToProcessOutDataLineOnLogSink
    - [PASS] should handle backup file creation gracefully
    - [PASS] should handle complex failure scenarios gracefully
    - [PASS] should only log exception info when backup is triggered
    - [PASS] should write to backup file when LogSink fails
  - failureToToProcessOutDataLineOnOutConsumer
    - [PASS] should fallback to LogSink failure handling when LogSink also fails
    - [PASS] should log error to LogSink when OutConsumer fails
