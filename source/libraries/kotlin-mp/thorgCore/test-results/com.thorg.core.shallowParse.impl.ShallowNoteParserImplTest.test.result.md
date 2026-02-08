---
spec: "com.thorg.core.shallowParse.impl.ShallowNoteParserImplTest"
status: PASSED
total: 25
passed: 25
failed: 0
skipped: 0
---

- GIVEN different types of titles
  - [PASS] WHEN title is empty double quotes
  - [PASS] WHEN title is empty single quotes
  - [PASS] WHEN title is in double quotes
  - [PASS] WHEN title is in single quotes
- WHEN note does not have parent
  - [PASS] THEN parent note name should be null
- WHEN parsing a note that has YAML front matter
  - BUT is missing a desc (description), which is not required for now.
    - [PASS] parse the note leaving description null
  - BUT is missing a title field
    - [PASS] THEN should should leave title as null
  - Invalid ID test cases
    - [PASS] note_invalidId_hasSpaces.md
    - [PASS] note_invalidId_isEmpty.md
- WHEN parsing a note with incorrect extension
  - THEN throw exception
    - [PASS] WITH correct message
    - We want to allow empty title to allow to even just account for when user deletes the title content
      - [PASS] WITH expected doc note id
      - [PASS] WITH file that has expected file name
- WHEN parsing a note with no YAML front matter
  - THEN throw exception
    - [PASS] WITH correct message
    - [PASS] WITH expected doc note id
    - [PASS] WITH file that has expected file name
- WHEN parsing a valid note
  - [PASS] THEN should have correct file name
  - [PASS] THEN should have correct file name without extension
  - [PASS] THEN should have correct file name without extension lowercase
  - [PASS] THEN should have correct parent note name lowercase
  - [PASS] THEN should return a note with correct desc
  - [PASS] THEN should return a note with correct id
  - [PASS] THEN should return a note with correct title
  - [PASS] markdownContentRaw should contain note content
  - [PASS] markdownContentRaw should not contain YAML data
  - [PASS] noteEntireTextRaw should contain YAML and note content
