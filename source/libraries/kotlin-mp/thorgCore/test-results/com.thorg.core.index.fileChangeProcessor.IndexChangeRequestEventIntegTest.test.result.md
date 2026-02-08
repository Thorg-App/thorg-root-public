---
spec: "com.thorg.core.index.fileChangeProcessor.IndexChangeRequestEventIntegTest"
status: PASSED
total: 7
passed: 7
failed: 0
skipped: 0
---

- IndexChangeRequestEvent
  - TO_DEINDEX intent
    - [PASS] SHOULD de-index file that is currently indexed
    - [PASS] SHOULD handle de-index request for non-indexed file gracefully
    - [PASS] SHOULD handle de-index request for path outside any vault gracefully
  - TO_INDEX intent
    - [PASS] SHOULD index file that exists but was not previously indexed
    - [PASS] SHOULD re-index file that is already indexed with updated content
  - deduplication
    - [PASS] SHOULD deduplicate IndexChangeRequestEvent with FileNotificationEvent for same path
    - [PASS] SHOULD deduplicate multiple IndexChangeRequestEvents for same file path
