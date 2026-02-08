package com.thorg.core.data.impl

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.FilePath
import com.asgard.core.platform.SimplifiedOS
import com.asgard.core.util.verify
import com.thorg.core.data.core.Note

class NoteUtil {
  companion object {
    fun doesNoteMatchFilePath(
      note: Note,
      filePath: FilePath,
    ): Boolean =
      (extractLowercaseFileNameWithoutExtensionFromPath(filePath.absoluteNormalizedPathStr) == note.noteNameLowercase) &&
        (extractDirectoryPath(filePath.absoluteNormalizedPathStr) == note.vault.directory.absoluteNormalizedPathStr)

    fun extractLowercaseNoteName(notePath: FilePath): String =
      extractLowercaseFileNameWithoutExtensionFromPath(notePath.absoluteNormalizedPathStr)


    fun extractLowercaseFileNameWithoutExtensionFromPath(path: String): String {
      verifyNoteNameExtension(path)


      val lastSlashIndex = getLastFileSeparatorIndex(path)
      return extractFileNameWithoutExtension(path.substring(lastSlashIndex + 1)).lowercase()
    }

    private fun getLastFileSeparatorIndex(path: String): Int = path.lastIndexOf(SimplifiedOS.CURRENT.fileSeparator)

    /** Extract original note name from markdown file path. */
    fun extractNoteNameFromFilePath(filePath: FilePath): String {
      val fileName = filePath.name

      verifyNoteNameExtension(fileName)

      return extractFileNameWithoutExtension(fileName)
    }

    private fun verifyNoteNameExtension(path: String) {
      verify(path.endsWith(".md") || path.endsWith(".md.thorg_tmp")) {
        MessageWithValues(
          "Note file path must end with .md OR .md.thorg_tmp",
          Val(path, ValType.FILE_PATH_STRING),
        )
      }
    }


    private fun extractDirectoryPath(path: String): String {
      val lastSlashIndex = getLastFileSeparatorIndex(path)

      return path.take(lastSlashIndex)
    }

    private fun extractFileNameWithoutExtension(fileName: String): String = fileName.substringBeforeLast(".")
  }
}
