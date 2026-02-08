package com.thorg.core.mutate.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.File
import com.asgard.core.file.FilePath
import com.thorg.core.data.core.Note
import com.thorg.core.index.fileChangeProcessor.data.IndexIntent
import com.thorg.core.orchestration.events.EventEmitter
import com.thorg.core.orchestration.events.data.IndexChangeRequestEvent

/**
 * [ManualFileChangesEventEmitter](thorg://notes/jgy5947ljlf1iss96tmtlrxjs)
 *
 * Emits events ourselves based on requested file changes. */
@AnchorPoint("anchor_point.VJRDYxrxFUXrNr1aUJv6Vuu2.E")
class ManualFileChangesEventEmitter(
  private val eventEmitter: EventEmitter,
) {
  suspend fun emitFilesCreated(filePaths: List<FilePath>) {
    emitWithIntent(filePaths, IndexIntent.TO_INDEX)
  }

  suspend fun emitFilesModified(filePaths: List<FilePath>) {
    emitWithIntent(filePaths, IndexIntent.TO_INDEX)
  }

  suspend fun emitFilesDeleted(filePaths: List<FilePath>) {
    emitWithIntent(filePaths, IndexIntent.TO_DEINDEX)
  }

  private suspend fun emitWithIntent(
    filePaths: List<FilePath>,
    intent: IndexIntent,
  ) {
    eventEmitter.enqueueEventForEmission(
      filePaths.map { filePath ->
        IndexChangeRequestEvent(
          filePath,
          intent,
        )
      },
    )
  }
}

suspend fun ManualFileChangesEventEmitter.emitFileModified(file: File) {
  this.emitFilesModified(
    listOf(file.path),
  )
}

suspend fun ManualFileChangesEventEmitter.emitFileModified(note: Note) {
  this.emitFilesModified(
    listOf(note.file.path),
  )
}
