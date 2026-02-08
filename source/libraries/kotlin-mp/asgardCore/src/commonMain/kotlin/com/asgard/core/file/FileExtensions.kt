package com.asgard.core.file

fun File.makeParentDirs(): File {
  this.parentDirectory.mkdirs()

  return this
}

fun File.writeText(
  text: String,
  vararg extraOptions: ExtraFileWriteOptions,
): File {
  if (extraOptions.contains(ExtraFileWriteOptions.CREATE_DIRECTORY_PATHS)) {
    this.makeParentDirs()
  }

  this.writeText(text)

  return this
}

/**
 * no return value: as it's not intuitive which value should be returned
 * the source file that we copied from or the destination copied file.
 *
 * @param destDirectory destination directory where we want to copy the file to.*/
fun File.copyTo(
  destDirectory: Directory,
  shouldOverwrite: Boolean = false,
): File {
  val sourceFile = this
  val destinationFile = destDirectory.resolve(this.name)

  return sourceFile.copyTo(destinationFile.path, shouldOverwrite)
}
