---
spec: "com.thorg.core.kernel.impl.vsc.MarkdownEchoCacheImplTest"
status: PASSED
total: 7
passed: 7
failed: 0
skipped: 0
---

- MarkdownEchoCacheImpl
  - GIVEN bidirectional flow
    - [PASS] WHEN Native→Webview then Webview→Native THEN both directions work correctly
  - GIVEN cache with entries
    - [PASS] WHEN clear is called THEN previously sent content is no longer echo
  - GIVEN cache with short expiration
    - [PASS] WHEN entry expires THEN same content is no longer echo
  - GIVEN content sent to Webview
    - [PASS] WHEN echo detected THEN entry is consumed so subsequent same content is NOT echo
    - [PASS] WHEN same content received FROM NativeEditor THEN NOT detected as echo
    - [PASS] WHEN same content received FROM Webview THEN detected as echo
  - GIVEN fresh cache
    - [PASS] WHEN checking for echo without prior send THEN returns false (not echo)
