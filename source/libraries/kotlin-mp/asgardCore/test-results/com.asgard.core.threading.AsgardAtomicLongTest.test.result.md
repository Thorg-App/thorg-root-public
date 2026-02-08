---
spec: "com.asgard.core.threading.AsgardAtomicLongTest"
status: PASSED
total: 47
passed: 47
failed: 0
skipped: 0
---

- addAndGet
  - [PASS] should add negative delta and return new value
  - [PASS] should add positive delta and return new value
  - [PASS] should add zero and return same value
  - [PASS] should work with large values
- compareAndSet
  - [PASS] should not update value when expected does not match current
  - [PASS] should return false for incorrect expected negative value
  - [PASS] should update value when expected matches current
  - [PASS] should work with negative values
  - [PASS] should work with same expected and new values
  - [PASS] should work with zero values
- constructor and initial value
  - [PASS] should initialize with default value 0
  - [PASS] should initialize with provided value
- decrementAndGet
  - [PASS] should decrement and return new value
  - [PASS] should handle multiple decrements
  - [PASS] should work with positive values
  - [PASS] should work with zero
- get
  - [PASS] should return current value
  - [PASS] should return updated value after set
- getAndAdd
  - [PASS] should return current value then add negative delta
  - [PASS] should return current value then add positive delta
  - [PASS] should return current value when adding zero
- getAndDecrement
  - [PASS] should return current value then decrement
  - [PASS] should work with negative values
  - [PASS] should work with zero
- getAndIncrement
  - [PASS] should return current value then increment
  - [PASS] should work with negative values
  - [PASS] should work with zero
- getAndSet
  - [PASS] should return previous value and set new value
  - [PASS] should work with negative values
  - [PASS] should work with same value
- incrementAndGet
  - [PASS] should handle multiple increments
  - [PASS] should increment and return new value
  - [PASS] should work with negative values
  - [PASS] should work with zero
- set
  - [PASS] should update value
  - [PASS] should work with Long.MAX_VALUE
  - [PASS] should work with Long.MIN_VALUE
  - [PASS] should work with negative values
  - [PASS] should work with zero
- toDouble
  - [PASS] should convert current value to Double
  - [PASS] should work with large values
  - [PASS] should work with negative values
  - [PASS] should work with zero
- toString
  - [PASS] should reflect changes in value
  - [PASS] should return string representation of current value
  - [PASS] should work with negative values
  - [PASS] should work with zero
