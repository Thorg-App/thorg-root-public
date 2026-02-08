---
spec: "com.thorg.core.visitHistory.integ.visitHistoryFile.VisitHistoryFileIntegTest"
status: PASSED
total: 11
passed: 11
failed: 0
skipped: 0
---

- VisitHistoryFileIntegTest
  - appendVisitPair
    - [PASS] should accept non-overlapping pairs
    - [PASS] should append pairs with trailing newline and maintain compactness
    - [PASS] should reject overlapping pairs
  - readAllVisitPairs
    - [PASS] should read all pairs from file
  - readLastVisitPair
    - [PASS] should return the last valid pair when there are multiple pairs with empty lines
    - [PASS] should throw if file contains only empty lines
    - [PASS] should throw if file does not exist
    - [PASS] should throw if file is empty
    - [PASS] should throw if there is no last pair that aligns with visit pair format
    - [PASS] should work when there is an empty line at the end
    - [PASS] should work when there no empty line at the end
