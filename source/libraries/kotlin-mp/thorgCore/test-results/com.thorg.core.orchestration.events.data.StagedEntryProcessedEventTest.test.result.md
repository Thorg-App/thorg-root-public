---
spec: "com.thorg.core.orchestration.events.data.StagedEntryProcessedEventTest"
status: PASSED
total: 17
passed: 17
failed: 0
skipped: 0
---

- toCompactJson() serialization
  - GIVEN StagedEntryProcessedEvent with note WHEN toCompactJson() called
    - [PASS] THEN should be valid JSON
    - [PASS] THEN should contain fileNotificationEvent field with event data
    - [PASS] THEN should contain filePath field
    - [PASS] THEN should contain intent field
    - [PASS] THEN should contain noteId field with the note's ID
    - [PASS] THEN should contain processingType field
    - [PASS] THEN should serialize successfully without ERROR_ON_SERIALIZATION
  - GIVEN StagedEntryProcessedEvent with various ProcessingType values
    - WHEN processingType is NO_OP_COULD_NOT_SHALLOW_PARSE
      - [PASS] THEN should serialize successfully
    - WHEN processingType is NO_OP_DEEMED_AS_NOT_IN_A_VAULT
      - [PASS] THEN should serialize successfully
    - WHEN processingType is NO_OP_DEEMED_NOT_MARKDOWN
      - [PASS] THEN should serialize successfully
    - WHEN processingType is PROCESSED
      - [PASS] THEN should serialize successfully
  - GIVEN StagedEntryProcessedEvent without note WHEN toCompactJson() called
    - [PASS] THEN should be valid JSON
    - [PASS] THEN should contain filePath field
    - [PASS] THEN should contain intent field for deindex
    - [PASS] THEN should contain processingType field
    - [PASS] THEN should not contain noteId field (omitted when null due to explicitNulls=false)
    - [PASS] THEN should serialize successfully without ERROR_ON_SERIALIZATION
