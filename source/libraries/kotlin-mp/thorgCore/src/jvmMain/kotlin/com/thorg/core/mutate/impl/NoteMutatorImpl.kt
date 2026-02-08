package com.thorg.core.mutate.impl

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.exception.surface.AsgardFileDoesNotExistException
import com.asgard.core.exception.surface.AtomicWriteSkippedException
import com.asgard.core.extensions.toVal
import com.asgard.core.file.File
import com.asgard.core.file.FileExtension
import com.asgard.core.out.OutFactory
import com.thorg.core.data.core.FrontMatter
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.Vault
import com.thorg.core.mutate.NoteFileWriter
import com.thorg.core.mutate.NoteMutator
import com.thorg.core.mutate.newNote.NewNoteFactory

class NoteMutatorImpl(
  private val newNoteFactory: NewNoteFactory,
  private val noteFileWriter: NoteFileWriter,
  manualFileChangesEventEmitter: ManualFileChangesEventEmitter,
  outFactory: OutFactory,
) : NoteMutator {
  private val out = outFactory.getOutForClass(NoteMutatorImpl::class)
  private val eventStrategyHandler = MutatorEventStrategyHandler(manualFileChangesEventEmitter)

  override suspend fun createNewNote(
    noteName: String,
    rawNoteContent: String,
    optionalFrontMatter: FrontMatter,
    vault: Vault,
    eventStrategy: NoteMutator.EventStrategy,
  ): Note {
    val newNote =
      newNoteFactory.createNewNote(
        noteName,
        rawNoteContent,
        optionalFrontMatter,
        vault,
      )

    eventStrategyHandler.handleNewNotesCreated(
      listOf(newNote),
      eventStrategy,
    )

    return newNote
  }

  override suspend fun writeToFile(
    note: Note,
    eventStrategy: NoteMutator.EventStrategy,
  ): File {
    val file = noteFileWriter.writeToFile(note)

    eventStrategyHandler.handleWrittenNotes(listOf(note), eventStrategy)

    return file
  }

  override suspend fun deleteNote(
    note: Note,
    eventStrategy: NoteMutator.EventStrategy,
  ) {
    deleteNote(note.filePath.toFile(), eventStrategy)
  }

  override suspend fun deleteNote(
    file: File,
    eventStrategy: NoteMutator.EventStrategy,
  ): File {
    file.delete()

    eventStrategyHandler.handleDeletedNotes(
      listOf(file),
      eventStrategy,
    )

    return file
  }

  override suspend fun updateNoteContentAndWriteToFile(
    note: Note,
    newMarkdownContent: String,
    eventStrategy: NoteMutator.EventStrategy,
  ): File {
    val file = noteFileWriter.updateNoteContentAndWriteToFile(note, newMarkdownContent)

    eventStrategyHandler.handleWrittenNotes(listOf(note), eventStrategy)

    return file
  }

  override suspend fun atomicallyWriteToFileIfPreviousUnchanged(
    previous: Note,
    new: Note,
    eventStrategy: NoteMutator.EventStrategy
  ) {
    require(
      previous.filePath == new.filePath
    ) {
      "Previous and New note must have the same file path for atomic write."
    }

    val tmpFilePath = new.filePath.addExtension(FileExtension.THORG_TMP)

    try {
      noteFileWriter.writeToFile(new, tmpFilePath)
    } catch (exc: Exception) {
      // An exception has occurred while writing temporary file, we clean up the
      // tmp file if it exists.
      if (tmpFilePath.exists()) {
        tmpFilePath.toFile().delete()
      }

      // And then we abort be re-throwing the exception.
      throw exc
    }

    val tmpFileWithNew = tmpFilePath.toFile()
    // At this point we have a temporary file written successfully, and we need to make sure
    // we are safe to move it over the previous file.

    try {
      val diskText = previous.file.readText()

      if (diskText == previous.noteEntireTextRaw) {
        out.debug("Updating the note atomically as previous content is unchanged on disk.") {
          listOf(
            previous.toVal("previous"),
            new.toVal("new")
          )
        }

        tmpFileWithNew.moveTo(
          previous.filePath,
          // We want to overwrite the previous file as we are doing an atomic write.
          shouldOverwrite = true
        )
      } else {
        throw AtomicWriteSkippedException(
          AtomicWriteSkippedException.SkipReason.CHANGE_DETECTED_DURING_REVISION,
          MessageWithValues(
            "Edge-Case: Previous file content has changed on disk, skipping atomic write.",
            previous.toVal("previous"),
            new.toVal("new")
          )
        )
      }
    } catch (exc: AsgardFileDoesNotExistException) {
      throw AtomicWriteSkippedException(
        AtomicWriteSkippedException.SkipReason.DESTINATION_FILE_DELETED,
        MessageWithValues(
          "Edge-Case: Previous file does not exist on disk, skipping atomic write.",
          previous.toVal("previous"),
          exc.toVal()
        )
      )
    } finally {
      if (tmpFileWithNew.exists()) {
        // Clean up the temporary file if it still exists, whether we had success or not.
        tmpFileWithNew.delete()
      }
    }
  }
}

private class MutatorEventStrategyHandler(
  // The direct eventEmitter is no longer needed if all calls go through fileChangeEventEmitter
  private val manualFileChangesEventEmitter: ManualFileChangesEventEmitter,
) {
  suspend fun handleNewNotesCreated(
    newNotes: List<Note>,
    eventStrategy: NoteMutator.EventStrategy,
  ) {
    when (eventStrategy) {
      NoteMutator.EventStrategy.NONE -> {
        // Do nothing. We don't want to trigger any events.
      }

      NoteMutator.EventStrategy.TRIGGER_POST_MUTATION -> {
        manualFileChangesEventEmitter.emitFilesCreated(
          newNotes.map { it.filePath },
        )
      }
    }
  }

  suspend fun handleWrittenNotes(
    notes: List<Note>,
    eventStrategy: NoteMutator.EventStrategy,
  ) {
    when (eventStrategy) {
      NoteMutator.EventStrategy.NONE -> {
        // Do nothing. We don't want to trigger any events.
      }

      NoteMutator.EventStrategy.TRIGGER_POST_MUTATION -> {
        manualFileChangesEventEmitter.emitFilesModified(
          notes.map { it.filePath },
        )
      }
    }
  }

  suspend fun handleDeletedNotes(
    deletedNotes: List<File>, // Assuming this is List<java.io.File>
    eventStrategy: NoteMutator.EventStrategy,
  ) {
    when (eventStrategy) {
      NoteMutator.EventStrategy.NONE -> {
        // Do nothing. We don't want to trigger any events.
      }

      NoteMutator.EventStrategy.TRIGGER_POST_MUTATION -> {
        manualFileChangesEventEmitter.emitFilesDeleted(
          deletedNotes.map { file ->
            file.path
          },
        )
      }
    }
  }
}
