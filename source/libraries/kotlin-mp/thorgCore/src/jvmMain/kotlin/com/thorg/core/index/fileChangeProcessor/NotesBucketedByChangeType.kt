package com.thorg.core.index.fileChangeProcessor

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.AsgardIllegalStateException
import com.asgard.core.file.watcher.FilePresence
import com.asgard.core.util.verify
import com.thorg.core.data.core.Note
import com.thorg.core.orchestration.events.data.FileNotificationEvent

data class NotesBucketedByChangeType(
  val addedOrModifiedNotes: List<Note>,
  val deletedNotePaths: List<String>,
) {
  constructor(
    createdNotes: List<Note>,
    updatedNotes: List<Note>,
    deletedNotePaths: List<String>,
  ) : this(
    createdNotes + updatedNotes,
    deletedNotePaths,
  )

  fun getNoteOrNullIfFileIsNotPresent(event: FileNotificationEvent): Note? =
    when (event.filePresence) {
      FilePresence.Present -> getNote(event)
      FilePresence.NotPresent -> null
    }

  private fun getNote(event: FileNotificationEvent): Note {
    verify(
      event.filePresence == FilePresence.Present,
      "Event must be for a file that exists",
    )

    (addedOrModifiedNotes)
      .find { it.filePath == event.filePath }
      .let {
        return it ?: throw AsgardIllegalStateException(
          MessageWithValues("Note not found for event", Val(event, ValType.EVENT)),
        )
      }
  }
}
