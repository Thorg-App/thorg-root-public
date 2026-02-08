---
spec: "com.thorg.core.index.searchIndex.impl.FullIndexNoteOsUpdatedReaderImplTest"
status: PASSED
total: 5
passed: 5
failed: 0
skipped: 0
---

- FullIndexNoteOsUpdatedReaderImpl
  - GIVEN Lucene index with notes
    - [PASS] WHEN note is deleted THEN readAll excludes deleted note
    - [PASS] WHEN readAll is called THEN all notes have osUpdatedMillis greater than 0
    - [PASS] WHEN readAll is called THEN returns all note IDs with their OS timestamps
  - GIVEN empty index
    - [PASS] WHEN readAll is called on empty initialized kernel THEN returns existing notes
  - GIVEN non-existent index directory
    - [PASS] WHEN readAll is called THEN returns empty list
