---
spec: "com.thorg.core.index.searchIndex.NoteNameLookupRequestTest"
status: PASSED
total: 7
passed: 7
failed: 0
skipped: 0
---

- NoteNameLookupRequest
  - GIVEN a request with a blank (whitespace only) lookup string
    - [PASS] THEN isEmptyOfQueryStrings() returns true
  - GIVEN a request with a non-blank lookup string
    - [PASS] THEN isEmptyOfQueryStrings() returns false
  - GIVEN a request with an empty lookup string
    - [PASS] THEN isEmptyOfQueryStrings() returns true
  - GIVEN a request with date filters
    - [PASS] THEN filters are accessible via CommonRetrieveRequest interface
  - GIVEN a request with default values
    - [PASS] THEN default values are null for optional fields
  - GIVEN a request with maxResultCount
    - [PASS] THEN maxResultCount is accessible
  - GIVEN any NoteNameLookupRequest
    - [PASS] THEN inSubtreeNameFilter is always null
