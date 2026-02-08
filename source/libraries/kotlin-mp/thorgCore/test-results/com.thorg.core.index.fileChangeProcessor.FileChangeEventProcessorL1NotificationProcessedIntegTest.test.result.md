---
spec: "com.thorg.core.index.fileChangeProcessor.FileChangeEventProcessorL1NotificationProcessedIntegTest"
status: PASSED
total: 6
passed: 6
failed: 0
skipped: 0
---

- FileChangeEventProcessorL1 event emission
  - [PASS] File missing during parse SHOULD emit processed event
  - [PASS] Invalid frontmatter value SHOULD emit processed event
  - [PASS] Missing required frontmatter field SHOULD emit processed event
  - [PASS] Non-markdown file SHOULD emit NO_OP_DEEMED_NOT_MARKDOWN
  - [PASS] Note missing frontmatter SHOULD emit processed event
  - [PASS] Successfully parsing note SHOULD emit processed event
