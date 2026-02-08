package com.thorg.core.index.searchIndex.impl.noteUpdatesTest.integ

data class ParentChildTestRequest(
  val parentNoteName: String,
  val childNoteNames: List<String>,
)

data class NoteContentFromIndexAfterUpdate(
  val noteName: String,
  val expectedToContain: String,
)
