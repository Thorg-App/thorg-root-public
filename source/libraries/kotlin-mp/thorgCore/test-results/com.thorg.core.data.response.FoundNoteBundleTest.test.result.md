---
spec: "com.thorg.core.data.response.FoundNoteBundleTest"
status: PASSED
total: 2
passed: 2
failed: 0
skipped: 0
---

- addDeduplicating
  - [PASS] WHEN different instances with same note ID THEN deduplicate based on note ID
  - [PASS] WHEN note already exists (same reference) THEN deduplicate
