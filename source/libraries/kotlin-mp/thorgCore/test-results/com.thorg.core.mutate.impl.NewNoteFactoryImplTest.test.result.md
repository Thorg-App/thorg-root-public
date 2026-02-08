---
spec: "com.thorg.core.mutate.impl.NewNoteFactoryImplTest"
status: PASSED
total: 4
passed: 4
failed: 0
skipped: 0
---

- createNewNote
  - [PASS] does not write to file if requested file already exists
  - [PASS] generates frontmatter with id before title
  - [PASS] throws an exception if file write fails
  - [PASS] writes to file and returns expected Note if no exception is throw
