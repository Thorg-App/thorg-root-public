package com.thorg.core.index.fileChangeProcessor.data.notification

import com.thorg.core.data.core.Note
import com.thorg.core.index.fileChangeProcessor.data.StagedEntry

/** Shallow parsed, file exists. */
data class ShallowParsedNoteExistsEvent(
  val stagedEntry: StagedEntry,
  val note: Note,
)
