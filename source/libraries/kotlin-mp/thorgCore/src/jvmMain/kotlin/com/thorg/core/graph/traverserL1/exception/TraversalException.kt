package com.thorg.core.graph.traverserL1.exception

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.AsgardBaseException
import com.thorg.core.data.core.NoteId

sealed class TraversalException(
  message: String,
  cause: Throwable? = null,
  vararg values: Val,
) : AsgardBaseException(message, cause, *values)

class NoteNotFoundException(
  noteId: NoteId,
  cause: Throwable? = null,
) : TraversalException(
    "Note not found during traversal",
    cause,
    Val(noteId, ValType.NOTE_ID),
  )
