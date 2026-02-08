package com.thorg.core.util.impl

import com.thorg.core.util.NoteIdGenerator

class NoteIDGeneratorImpl : NoteIdGenerator {
  /** See design notes: [Note Id Generation](thorg://notes/3iwjiwvoh3znmgdaso7z317/) */
  override fun generateUniqueNoteId(
    length: Int,
    allowedChars: List<Char>,
  ): String = getRandomIdString(length, allowedChars)
}
