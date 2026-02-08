package com.thorg.testsetup.data

import com.asgard.core.annotation.SingleUse
import com.asgard.core.file.Directory
import com.asgard.core.file.File
import com.asgard.core.file.moveTo
import com.asgard.core.util.verify
import com.thorg.core.data.impl.NoteUtil
import com.thorg.core.mutate.impl.ManualFileChangesEventEmitter
import com.thorg.testsetup.extensions.copyThroughMoveFromTmp

data class PreCopiedNotesReadyForMove(
  /** Where these notes are going to be copied. */
  val destinationDir: Directory,
  /** Where the notes are staged, to be ready for move.  */
  val stagingDir: Directory,
  val filesToMove: List<File>,
  val parsedList: List<TestNoteContentData>,
) {
  fun noteNames(): List<String> = filesToMove.map { NoteUtil.extractNoteNameFromFilePath(it.path) }

  private var wasMoved = false

  /**
   *  This method will copy the notes to destination directory. This can be called multiple times.
   *
   *  As this will be a copy this will not be as fast as [moveToDestinationDirectory].
   *
   *  @param shouldOverwrite will default to TRUE as this is used for integration tests
   *  where we typically want to overwrite what exists to simulate editing. */
  fun copyToDestinationDirectory(shouldOverwrite: Boolean = true): Copied {
    require(!wasMoved) {
      "Already moved to destination directory, cannot call copy after move has occurred."
    }

    val filesInDestinationDir =
      filesToMove
        .map {
          // Aiming to minimize the intermediate state of the file.
          it.copyThroughMoveFromTmp(destinationDir, shouldOverwrite)
        }

    return constructCopied(filesInDestinationDir)
  }

  @SingleUse
  suspend fun moveToDestinationDirectory(fileChangesEventEmitter: ManualFileChangesEventEmitter? = null): Copied {
    require(!wasMoved) { "Already moved to destination directory" }
    wasMoved = true

    // ACTUAL MOVE: We should be doing very minimal processing after this point
    // as we have already kick-started any Thorg indexing that could be happening
    // by moving the files.
    val filesInDestinationDir =
      filesToMove
        // We already verified that the files should not clash at destination directory
        // by name. The reason for 'shouldOverwrite = true' is to avoid checks performed
        // by 'moveTo' when shouldOverwrite is false. Given that this is only meant for
        // usage in tests, and that we already performed the verification check this is
        // seen as safe enough for the sake of performance of tests.
        .moveTo(destinationDir, shouldOverwrite = true)

    fileChangesEventEmitter?.emitFilesModified(
      filesInDestinationDir.map { it.path },
    )

    return constructCopied(filesInDestinationDir)
  }

  private fun constructCopied(filesInDestinationDir: List<File>): Copied {
    // Zip the parsed data with the moved files
    verify(
      parsedList.size == filesInDestinationDir.size,
      "Parsed list size should be equal to moved files size",
    )

    val searchTestNotes =
      filesInDestinationDir.zip(parsedList).map { (file, contentData) ->
        SearchTestNote(file, contentData)
      }

    return Copied(destinationDir, searchTestNotes)
  }
}
