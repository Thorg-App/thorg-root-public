package com.thorg.testsetup.data

import com.asgard.core.file.Directory
import com.asgard.core.file.File

/**
 * Source notes. This will be pointers to the Git repository containing content for tests.
 * We should not be modifying these files directly.
 *
 * We can make copies from these source files and then feel free to modify.
 */
data class PristineSourceDataNote(
  val file: File,
) {
  /** Copies the file to destination directory as long as a file with the same name is not there already. */
  fun copyToStaging(
    stagingDir: Directory,
    shouldAppendReversedIdToContent: Boolean,
  ): StagedTestNote {
    val destinationPath = stagingDir.resolve(file.name).path

    destinationPath.verifyDoesNotExists()

    file.copyTo(destinationPath, shouldOverwrite = false)

    val destinationFile = destinationPath.toFile()

    return StagedTestNote(destinationFile, shouldAppendReversedIdToContent)
  }
}
