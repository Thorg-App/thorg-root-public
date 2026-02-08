package com.asgard.core.file

/**
 * Copies the files into the directory,
 *
 * shouldOverwrite==false: throws if the file with the same name already exists in
 *                        destination directory.
 *
 * no return value: as it's not intuitive which value should be returned
 * the source file that we copied from or the destination copied file. */
fun List<File>.copyTo(
  destinationDir: Directory,
  shouldOverwrite: Boolean = false,
) {
  if (!shouldOverwrite) {
    destinationDir.verifyDoesNotContainFileNamesAs(this)
  }

  this.forEach { file ->
    file.copyTo(destinationDir, shouldOverwrite)
  }
}

/**
 * Moves the files into the directory,
 *
 * shouldOverwrite==false: throws if the file with the same name already exists in
 *                        destination directory.
 *
 * @return moved files.                       */
fun List<File>.moveTo(
  destinationDir: Directory,
  shouldOverwrite: Boolean = false,
): List<File> {
  if (!shouldOverwrite) {
    destinationDir.verifyDoesNotContainFileNamesAs(this)
  }

  return this.map { file ->
    file.moveTo(destinationDir, shouldOverwrite)
  }
}
