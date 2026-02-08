---
spec: "com.asgard.core.threading.parallel.ParallelExecutorTest"
status: PASSED
total: 3
passed: 3
failed: 0
skipped: 0
---

- forEachInParallelUnorderedCatching
  - [PASS] WHEN EVEN numbers fail THEN collect them as failures
  - [PASS] WHEN called on items THEN process all items in parallel
- mapInParallelUnorderedCatching
  - [PASS] WHEN called on items THEN process all items in parallel
