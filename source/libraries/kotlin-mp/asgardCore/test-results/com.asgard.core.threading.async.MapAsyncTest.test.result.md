---
spec: "com.asgard.core.threading.async.MapAsyncTest"
status: PASSED
total: 17
passed: 17
failed: 0
skipped: 0
---

- concurrency behavior verification
  - [PASS] should maintain order despite variable execution times
  - [PASS] should verify all tasks complete even with exceptions
  - [PASS] should work with concurrency higher than collection size
- edge cases
  - [PASS] should handle exceptions in transformation
  - [PASS] should handle large collections
  - [PASS] should handle suspending transformations that throw
  - [PASS] should work with complex transformations
  - [PASS] should work with different data types
- mapAsync with concurrency limit
  - [PASS] should handle empty collection with concurrency limit
  - [PASS] should handle single element with concurrency limit
  - [PASS] should preserve order with concurrency limit
  - [PASS] should respect concurrency limit
  - [PASS] should transform all elements with concurrency limit
- mapAsync without concurrency limit
  - [PASS] should handle empty collection
  - [PASS] should handle single element
  - [PASS] should preserve order of results
  - [PASS] should transform all elements
