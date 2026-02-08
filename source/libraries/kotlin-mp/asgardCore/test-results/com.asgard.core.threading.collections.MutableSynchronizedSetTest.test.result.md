---
spec: "com.asgard.core.threading.collections.MutableSynchronizedSetTest"
status: PASSED
total: 18
passed: 18
failed: 0
skipped: 0
---

- GIVEN empty set
  - WHEN add element
    - [PASS] THEN returns true
    - [PASS] THEN size is 1
- GIVEN set constructed with starting values
  - WHEN toSet is called
    - [PASS] THEN returns those starting values
- GIVEN set for clear
  - WHEN clear
    - [PASS] THEN isEmpty returns true
    - [PASS] THEN size is 0
- GIVEN set for contains check
  - WHEN contains is called
    - [PASS] THEN returns false for absent element
    - [PASS] THEN returns true for present element
- GIVEN set for removeAll
  - WHEN removeAll [beta, delta]
    - [PASS] THEN remaining elements are [alpha, gamma]
    - [PASS] THEN returns true
    - [PASS] THEN size is 2
- GIVEN set for retainAll
  - WHEN retainAll [beta, gamma]
    - [PASS] THEN remaining elements are [beta, gamma]
    - [PASS] THEN returns true
    - [PASS] THEN size is 2
- GIVEN set with existing element
  - WHEN add same element
    - [PASS] THEN returns false
    - [PASS] THEN size remains 1
- GIVEN set with three elements
  - WHEN remove existing element
    - [PASS] THEN removed element is no longer contained
    - [PASS] THEN returns true
    - [PASS] THEN size decreases by 1
