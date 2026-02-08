---
spec: "com.thorg.core.index.searchIndex.impl.analyzer.FileNameAnalyzerTest"
status: PASSED
total: 18
passed: 18
failed: 0
skipped: 0
---

- CustomPatternAnalyzer
  - Test separation
    - GIVEN a text with words separated by '.', '_', '-' and space
      - [PASS] WHEN tokenizing the text THEN it should be split into [word1, word2, word3, word4, word5]
    - [PASS] WHEN ! AND space than split
    - [PASS] WHEN : AND space than split
    - [PASS] WHEN : than split
    - [PASS] WHEN ; AND space than split
    - [PASS] WHEN ; than split
    - [PASS] WHEN ? than split
    - [PASS] WHEN comma AND space than split
    - [PASS] WHEN comma than split
    - [PASS] WHEN dash THEN split
    - [PASS] WHEN dot THEN split
    - [PASS] WHEN multiple dashes THEN split
    - [PASS] WHEN multiple dots THEN split
    - [PASS] WHEN multiple mixed separators THEN split
    - [PASS] WHEN multiple spaces THEN split
    - [PASS] WHEN multiple underscores THEN split
    - [PASS] WHEN space THEN split
    - [PASS] WHEN underscore THEN split
