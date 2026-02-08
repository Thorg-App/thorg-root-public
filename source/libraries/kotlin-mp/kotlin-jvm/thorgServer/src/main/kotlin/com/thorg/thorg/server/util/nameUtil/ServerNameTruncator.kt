package com.thorg.thorg.server.util.nameUtil

import com.thorg.core.data.core.Note
import com.thorg.core.noteName.truncation.NoteNameTruncator
import com.thorg.thorg.serverInterface.data.value.NameTruncationSize

private val noteNameTruncator = NoteNameTruncator.standard()

/**
 * Wrapper around core truncation functionality that makes it statically
 * available during server processing  */
object ServerNameTruncator {
  fun truncateIfMaxLengthIsPresentNullOtherwise(
    nameTruncationSize: NameTruncationSize?,
    note: Note,
  ): String? {
    val maxSize = nameTruncationSize?.maxSize

    if (maxSize == null || maxSize <= 0) {
      // No truncation requested, return original name
      return null
    }

    return noteNameTruncator.truncate(
      note.noteNameOriginalCase,
      maxSize,
    )
  }
}
