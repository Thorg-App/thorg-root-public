---
spec: "com.thorg.core.index.searchIndex.impl.SearchIndexImplTest"
status: PASSED
total: 3
passed: 3
failed: 0
skipped: 0
---

- GIVEN workspace test data initialized to [SearchIsReady,LookupIsReady]
  - Update tests
    - Testing that we can add a test note to an existing index and search for it(note does not exist in a file), created directly as a Note object
      - [PASS] Search request string='search-index.test.note-abc123'
    - Testing that when we delete a note from the index, it does not show up in search results
      - [PASS] Search request string='search-index.test.note-abc123'
    - Testing that when we rename a note with an existing ID in the index,the original note name is removed from the index and the new note name is added
      - [PASS] Search request string='search-index.test.note-abc123'
