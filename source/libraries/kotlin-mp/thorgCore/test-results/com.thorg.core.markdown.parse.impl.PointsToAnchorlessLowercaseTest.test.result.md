---
spec: "com.thorg.core.markdown.parse.impl.PointsToAnchorlessLowercaseTest"
status: PASSED
total: 7
passed: 7
failed: 0
skipped: 0
---

- extractNoteName
  - [PASS] should extract note name from dendron style links
  - [PASS] should extract note name from vault path style links
  - [PASS] should extract note name from wiki style links
  - [PASS] should keep .md when it has it in the link
- extractVaultName
  - [PASS] should extract vault name from dendron style links
  - [PASS] should extract vault name from vault path style links
  - [PASS] should return null for links without vault specification
