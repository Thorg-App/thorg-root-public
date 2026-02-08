---
spec: "com.thorg.core.index.searchIndex.impl.focusedTests.ExactSearchIntegTest"
status: PASSED
total: 12
passed: 12
failed: 0
skipped: 0
---

- Exact search for compound terms
  - GIVEN a note with compound term 'JvmInline' in title
    - [PASS] WHEN searching 'JVMINLINE' (uppercase) THEN should find the note
    - [PASS] WHEN searching 'JvmInline' (mixed case) THEN should find the note
    - [PASS] WHEN searching 'inline' (component) THEN should find the note
    - [PASS] WHEN searching 'jvm' (component) THEN should find the note
    - [PASS] WHEN searching 'jvminline' THEN should find the note
  - GIVEN note with compound term in content
    - [PASS] WHEN searching 'jvmfield' THEN should find note via content exact field
    - [PASS] WHEN searching 'jvmstatic' THEN should find note via content exact field
  - GIVEN note with multiple compound terms
    - [PASS] WHEN searching 'dataclass' THEN should find note
    - [PASS] WHEN searching 'jvminline' THEN should find note
  - GIVEN note with special characters in compound terms
    - [PASS] WHEN searching 'jvminline' THEN should find note via component match
  - GIVEN notes with 'DataClass' vs 'data class' (compound vs separated)
    - [PASS] WHEN searching 'data' (component) THEN should find both notes
    - [PASS] WHEN searching 'dataclass' (no space) THEN should find compound term note
