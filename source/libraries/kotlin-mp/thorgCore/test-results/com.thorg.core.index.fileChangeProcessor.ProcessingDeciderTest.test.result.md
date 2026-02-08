---
spec: "com.thorg.core.index.fileChangeProcessor.ProcessingDeciderTest"
status: PASSED
total: 10
passed: 10
failed: 0
skipped: 0
---

- GIVEN a StagedResult with file NOT in vault
  - WHEN splitByWhetherWeWillProcessOrNot
    - [PASS] THEN the file appears in toIgnoreDueToBeingOutOfVault.toIndex
    - [PASS] THEN toProcess.toIndex is empty
- GIVEN a StagedResult with file in valid vault
  - WHEN splitByWhetherWeWillProcessOrNot
    - [PASS] THEN the file appears in toProcess.toIndex
    - [PASS] THEN toIgnoreDueToBeingOutOfVault.toIndex is empty
- GIVEN deindex events
  - WHEN splitByWhetherWeWillProcessOrNot
    - [PASS] THEN deindex events always go to toProcess.toDeIndex
    - [PASS] THEN toIgnoreDueToBeingOutOfVault.toDeindex is empty
- GIVEN deleted file path in vault (file does not exist on disk)
  - WHEN splitByWhetherWeWillProcessOrNot
    - [PASS] THEN deleted file appears in toProcess.toIndex
    - [PASS] THEN toIgnoreDueToBeingOutOfVault.toIndex is empty
- GIVEN directory path in vault (.thorg directory case)
  - WHEN splitByWhetherWeWillProcessOrNot
    - [PASS] THEN directory appears in toIgnoreDueToBeingOutOfVault.toIndex
    - [PASS] THEN toProcess.toIndex is empty
