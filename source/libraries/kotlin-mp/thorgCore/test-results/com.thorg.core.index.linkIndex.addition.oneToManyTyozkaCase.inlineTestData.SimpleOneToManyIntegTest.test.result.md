---
spec: "com.thorg.core.index.linkIndex.addition.oneToManyTyozkaCase.inlineTestData.SimpleOneToManyIntegTest"
status: PASSED
total: 3
passed: 3
failed: 0
skipped: 0
---

- SimpleOneToManyIntegTest
  - WHEN note is added with multiple targets (targets added sequentially)
    - [PASS] Targets should have one incoming link which also contains all targets
    - [PASS] origin one link should have all targets
    - [PASS] origin should have one link
