---
spec: "com.thorg.core.index.searchIndex.impl.analyzer.NoteContentTextAnalyzerBehaviorTest"
status: PASSED
total: 6
passed: 6
failed: 0
skipped: 0
---

- NoteContentTextAnalyzer word delimiter behavior
  - [PASS] WHEN given 'ArrayList' THEN should split into 'array' and 'list'
  - [PASS] WHEN given 'Data123Class' THEN should split on case and numbers
  - [PASS] WHEN given 'DataClass' THEN should split into 'data' and 'class'
  - [PASS] WHEN given 'JvmInline annotation' THEN should split compound and keep separate words
  - [PASS] WHEN given 'JvmInline' THEN should split into 'jvm' and 'inline'
  - [PASS] WHEN given 'Understanding JvmInline annotation' THEN should split compound terms
