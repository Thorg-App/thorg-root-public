---
spec: "com.thorg.core.visitHistory.integ.searchRelated.VisitHistorySearchOrderAfterNoteModifyIntegTest"
status: PASSED
total: 2
passed: 2
failed: 0
skipped: 0
---

- VisitHistorySearchOrderAfterNoteModifyIntegTest
  - WHEN we modified note files
    - [PASS] Start out note2 has later visit data and hence should be on top
    - WHEN we modify note-1 to have newer visit date than note-2
      - [PASS] note-1 should now be on top
