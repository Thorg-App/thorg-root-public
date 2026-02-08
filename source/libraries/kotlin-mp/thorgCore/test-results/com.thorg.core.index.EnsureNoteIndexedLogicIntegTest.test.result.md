---
spec: "com.thorg.core.index.EnsureNoteIndexedLogicIntegTest"
status: PASSED
total: 9
passed: 9
failed: 0
skipped: 0
---

- getOrIndexNote
  - [PASS] SHOULD index valid note with frontmatter
  - [PASS] SHOULD parse note without updated date successfully (updated field is no longer required)
  - [PASS] SHOULD return immediately if note already indexed
  - [PASS] SHOULD throw IllegalArgumentException for file outside vault
  - [PASS] SHOULD throw IllegalArgumentException for non-existent file
  - [PASS] SHOULD throw NoteCouldNotBeIndexedException for non-markdown file
  - [PASS] SHOULD throw NoteCouldNotBeIndexedException for note with id containing spaces
  - [PASS] SHOULD throw NoteCouldNotBeIndexedException for note with missing id
  - [PASS] SHOULD throw NoteCouldNotBeIndexedException for note without frontmatter
