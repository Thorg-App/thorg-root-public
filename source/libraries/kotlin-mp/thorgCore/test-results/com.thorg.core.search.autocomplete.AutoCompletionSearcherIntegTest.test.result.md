---
spec: "com.thorg.core.search.autocomplete.AutoCompletionSearcherIntegTest"
status: PASSED
total: 14
passed: 14
failed: 0
skipped: 0
---

- AutoCompletionSearcher
  - GIVEN AutoCompletionResult items
    - WHEN searching and getting results
      - [PASS] THEN items have populated noteId
      - [PASS] THEN items have populated noteName
      - [PASS] THEN items have populated vaultName
      - [PASS] THEN items have populated vaultPath
  - GIVEN no matching notes
    - WHEN searching for non-existent term
      - [PASS] THEN returns empty result
  - GIVEN no matching notes exist
    - WHEN searching with query that matches nothing
      - [PASS] THEN result size is zero
      - [PASS] THEN returns empty result gracefully (no exception)
  - GIVEN notes exist in workspace
    - WHEN searching with blank query (whitespace)
      - [PASS] THEN returns recently visited notes (not empty)
    - WHEN searching with empty query
      - [PASS] THEN returns recently visited notes (not empty)
  - GIVEN notes with various characteristics
    - WHEN searching for 'kotlin'
      - [PASS] THEN results are deduplicated (no duplicate note names)
      - [PASS] THEN results contain notes with 'kotlin' in name
      - [PASS] THEN returns results
    - WHEN searching with custom maxResults=5
      - [PASS] THEN respects custom max results limit
    - WHEN searching with default maxResults
      - [PASS] THEN respects default max results limit of 20
