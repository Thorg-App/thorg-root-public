---
spec: "com.thorg.core.data.impl.BasicNoteMetadataFormatterImplUnixyIntegTest"
status: PASSED
total: 1
passed: 1
failed: 0
skipped: 0
---

- BasicNoteMetadataFormatterImpl on Unixy
  - GIVEN a vault at $tmpDir/my-vault
    - WHEN formatting note metadata for 'my-note'
      - [PASS] THEN fullFilePath uses forward slash separator
