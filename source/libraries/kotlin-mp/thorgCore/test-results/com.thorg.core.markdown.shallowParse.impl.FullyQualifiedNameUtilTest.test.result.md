---
spec: "com.thorg.core.markdown.shallowParse.impl.FullyQualifiedNameUtilTest"
status: PASSED
total: 3
passed: 3
failed: 0
skipped: 0
---

- GIVEN lowercase vault and note names
  - WHEN combine
    - [PASS] THEN returns vault/notename
- GIVEN uppercase note name in non-release build
  - WHEN combine
    - [PASS] THEN verification fails with AsgardVerifyException
- GIVEN uppercase vault name in non-release build
  - WHEN combine
    - [PASS] THEN verification fails with AsgardVerifyException
