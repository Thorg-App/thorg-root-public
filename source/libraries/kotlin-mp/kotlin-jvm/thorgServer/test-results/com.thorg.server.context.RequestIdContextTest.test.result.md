---
spec: "com.thorg.server.context.RequestIdContextTest"
status: PASSED
total: 5
passed: 5
failed: 0
skipped: 0
---

- withRequestId
  - [PASS] clears request ID outside withRequestId block
  - [PASS] defaults to unknown when request ID attribute is missing
  - [PASS] preserves request ID across dispatcher switches
  - [PASS] returns the block result
  - [PASS] sets request ID in coroutine context
