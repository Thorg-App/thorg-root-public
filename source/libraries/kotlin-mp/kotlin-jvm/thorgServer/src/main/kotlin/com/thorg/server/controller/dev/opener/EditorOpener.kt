package com.thorg.server.controller.dev.opener

import com.asgard.core.file.File

data class FileWithLine(
  val file: File,
  val line: Int,
)

/** Interface to abstract opening files in editors such as Intellij/VSCode */
interface EditorOpener {
  suspend fun openFile(filePath: String)

  suspend fun openFileAtLine(fileWithLine: FileWithLine)
}
