---
spec: "com.asgard.core.util.time.RelativePastTimeTest"
status: PASSED
total: 27
passed: 27
failed: 0
skipped: 0
---

- TimeSpec
  - Data class behavior
    - Equality and hashCode
      - [PASS] should have proper equality for DaysAgo
      - [PASS] should have proper equality for HoursAgo
      - [PASS] should have proper equality for MonthsAgo
      - [PASS] should have proper equality for WeeksAgo
      - [PASS] should have proper equality for YearsAgo
    - Object identity
      - [PASS] should have same identity for StartOfToday
      - [PASS] should have same identity for StartOfYesterday
  - DaysAgo
    - [PASS] should go back X days and start at beginning of that day
    - [PASS] should handle multiple days
  - Edge Cases
    - Large values
      - [PASS] should handle large days values
      - [PASS] should handle large hours values
    - Zero values
      - [PASS] should handle zero days correctly
      - [PASS] should handle zero hours correctly
      - [PASS] should handle zero months correctly
      - [PASS] should handle zero weeks correctly
      - [PASS] should handle zero years correctly
  - Factory methods
    - [PASS] should create instances via companion object methods
  - HoursAgo
    - [PASS] should subtract exact hours from current time preserving minutes and seconds
  - MonthsAgo
    - [PASS] should go back X months and start at beginning of that day
    - [PASS] should handle month boundary edge cases
  - StartOfToday
    - [PASS] should return midnight of today
  - StartOfYesterday
    - [PASS] should return midnight of yesterday
  - Time range consistency
    - [PASS] should always return non-null 'from' time in all implementations
    - [PASS] should always return null for 'to' time in all implementations
  - WeeksAgo
    - [PASS] should go back X weeks and start at beginning of that day
  - YearsAgo
    - [PASS] should go back X years and start at beginning of that day
    - [PASS] should handle leap year correctly
