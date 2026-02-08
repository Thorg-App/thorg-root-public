---
spec: "com.asgard.core.out.ThreadInfoProviderImplTest"
status: PASSED
total: 2
passed: 2
failed: 0
skipped: 0
---

- getThreadInfo
  - [PASS] when kotlinx.coroutines.debug is not set then give null
  - [PASS] when kotlinx.coroutines.debug is set then give thread info
