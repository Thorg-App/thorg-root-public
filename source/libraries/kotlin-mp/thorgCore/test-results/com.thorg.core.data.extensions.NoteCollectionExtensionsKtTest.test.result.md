---
spec: "com.thorg.core.data.extensions.NoteCollectionExtensionsKtTest"
status: PASSED
total: 6
passed: 6
failed: 0
skipped: 0
---

- containsByFilePath()
  - [PASS] Should return false if the note is not present in the collection
  - [PASS] Should return true if the note is present in the collection
- filePathsSorted()
  - [PASS] Should return sorted file paths
- getTopKNotesByMaxUpdateDate
  - [PASS] Should return notes sorted by max update date
- names()
  - isOriginalCase = false
    - [PASS] Should return lowercase names
  - isOriginalCase = true
    - [PASS] Should return original case names
