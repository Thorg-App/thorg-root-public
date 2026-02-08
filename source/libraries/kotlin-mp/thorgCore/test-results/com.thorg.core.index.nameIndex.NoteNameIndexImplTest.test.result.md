---
spec: "com.thorg.core.index.nameIndex.NoteNameIndexImplTest"
status: PASSED
total: 16
passed: 16
failed: 0
skipped: 0
---

- updateNoteNameIndex
  - [PASS] If a deleted note shares a name with another vault, that entry is not deleted from the index
  - [PASS] If a note is added, it shows up in the child index of the parent
  - [PASS] If a note is deleted which does not exist in the index, nothing breaks
  - [PASS] If a note is deleted with no shared name in other vaults, that entry is deleted from the children index
  - [PASS] If a note is deleted with no shared name in other vaults, that entry is deleted from the note name index
  - [PASS] If a note was deleted which was an only child, and the parent was a stub, the stub is deleted
  - [PASS] If a note with the same name is deleted and added, it appears in the note name index and child index as though it were only added
  - [PASS] If deleted note has a stub that has other stub then no stubs are deleted. Visualization at [deletion eg#3](thorg://notes/rjyahrquli0108ru2mcct5c)
  - [PASS] If note deleted that has a note named alike it but with different letter casing
  - [PASS] If one note with multiple stub ancestors exists and new note with different casing (same lowercase) is added. Then the new note is separately added to index.
  - [PASS] If one note with multiple stub ancestors is added.
  - [PASS] If two notes with multiple stubs in between are added, multiple stubs are added
  - [PASS] In the case of multiple useless stubs above the deleted note, all useless stubs are deleted until hitting a real note
  - [PASS] When real note ancestor are deleted but leaf remains then stubs are put in ancestors places.
  - [PASS] When real note with children gets deleted a stub is created in its place to point to the previous children notes.
  - [PASS] if a deleted note shares a note name, the child index is not deleted
