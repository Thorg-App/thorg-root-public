package com.asgard.core.file

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.surface.AsgardFileAlreadyExistsException

/** Verifies that the directory does not contain file names that match the file names of the given list.
 *
 * NOT-RECURSIVE: it will only check against the file names that are directly within the directory. */
fun Directory.verifyDoesNotContainFileNamesAs(files: List<File>) {
  val fileNames = listFiles().map { it.name }

  val matchingFileNames = fileNames.intersect(files.map { it.name }.toSet())

  if (matchingFileNames.isNotEmpty()) {
    throw AsgardFileAlreadyExistsException(
      MessageWithValues(
        "Directory contains file names that match the file names of the given list",
        Val(matchingFileNames, ValType.LIST_OF_FILES),
      ),
    )
  }
}
