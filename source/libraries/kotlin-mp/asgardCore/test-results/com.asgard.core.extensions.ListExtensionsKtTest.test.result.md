---
spec: "com.asgard.core.extensions.ListExtensionsKtTest"
status: PASSED
total: 20
passed: 20
failed: 0
skipped: 0
---

- List<T>.addIfNotNull
  - adding non-null element to empty list
    - [PASS] contains only the added element
    - [PASS] creates single-element list
  - adding non-null element to non-empty list
    - [PASS] contains original elements plus new element
    - [PASS] does not modify original list
    - [PASS] increases size by 1
  - adding null element to empty list
    - [PASS] remains empty
    - [PASS] returns empty list
  - adding null element to non-empty list
    - [PASS] maintains same size
    - [PASS] returns original list
- List<T>.splitAt
  - index out of bounds
    - [PASS] throws for index > size
    - [PASS] throws for negative index
  - valid split at 0 on a 2‑element list
    - [PASS] has after of size 2
    - [PASS] has before of size 0
    - [PASS] recombines to original
  - valid split at 1 on a 3‑element list
    - [PASS] has after of size 2
    - [PASS] has before of size 1
    - [PASS] recombines to original
  - valid split at 498 on a 500‑element list
    - [PASS] has after of size 2
    - [PASS] has before of size 498
    - [PASS] recombines to original
