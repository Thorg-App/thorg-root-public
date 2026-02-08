---
spec: "com.thorg.core.noteName.truncation.impl.util.TruncationBudgetUtilTest"
status: PASSED
total: 8
passed: 8
failed: 0
skipped: 0
---

- GIVEN budget 0
  - WHEN calculateBudgets
    - [PASS] THEN left budget is 0
    - [PASS] THEN right budget is 0
- GIVEN budget 100 and 50% split
  - WHEN calculateBudgets
    - [PASS] THEN left budget is 50
    - [PASS] THEN right budget is 50
- GIVEN budget 100 and 70% split
  - WHEN calculateBudgets
    - [PASS] THEN left budget is 70
    - [PASS] THEN right budget is 30
- GIVEN budget 101 and 50% split
  - WHEN calculateBudgets
    - [PASS] THEN left budget is 50 due to toInt truncation
    - [PASS] THEN right budget is 51 (remainder goes to right)
