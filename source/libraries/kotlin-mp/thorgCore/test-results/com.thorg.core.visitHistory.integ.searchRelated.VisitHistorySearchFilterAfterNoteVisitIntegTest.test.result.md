---
spec: "com.thorg.core.visitHistory.integ.searchRelated.VisitHistorySearchFilterAfterNoteVisitIntegTest"
status: PASSED
total: 2
passed: 2
failed: 0
skipped: 0
---

- GIVEN 2 existing notes with the SAME markdown content
  - WHEN we visited note-1 and after visited note-2
    - WHEN we filter by visit date
      - [PASS] WHEN search with filtering criteria matching note 1 THEN only match note-1
      - [PASS] WHEN search with filtering criteria matching note 2 THEN only match note-2
