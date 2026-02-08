package com.thorg.testsetup.extensions

import com.asgard.core.file.Directory
import com.asgard.core.file.File
import com.asgard.core.testTools.tmpTestDir
import com.asgard.core.util.uuidFactory

/**
 * Attempt to decrease intermediate state of the file. */
fun File.copyThroughMoveFromTmp(
  destDirectory: Directory,
  shouldOverwrite: Boolean = false,
): File {
  val sourceFile = this
  val destinationFile = destDirectory.resolve(this.name)
  val tmpFile = tmpTestDir().resolve(uuidFactory().randomUUID())

  sourceFile.copyTo(
    tmpFile.path,
    // We are copying to a UUID there should not be a reason to overwrite.
    shouldOverwrite = false,
  )

  tmpFile.moveTo(destinationFile, shouldOverwrite)

  return destinationFile
}
