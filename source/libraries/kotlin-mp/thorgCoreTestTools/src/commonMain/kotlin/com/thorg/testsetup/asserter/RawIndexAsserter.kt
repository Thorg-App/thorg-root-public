package com.thorg.testsetup.asserter

/**
 * This lucene index asserter is going to be looking at the lucene files directly
 * instead of using searcher. */
interface RawIndexAsserter {
  suspend fun assertContainsNoteId(noteId: String)

  suspend fun assertDoesNotContainNoteId(noteId: String)

  suspend fun assertSizeOfDocuments(size: Int)
}

suspend fun RawIndexAsserter.assertContainsNoteIds(noteIds: List<String>) {
  for (noteId in noteIds) {
    this.assertContainsNoteId(noteId)
  }
}
