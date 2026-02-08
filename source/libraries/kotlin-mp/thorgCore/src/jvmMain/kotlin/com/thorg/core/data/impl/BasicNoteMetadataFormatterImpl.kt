package com.thorg.core.data.impl

import com.asgard.core.platform.SimplifiedOS
import com.thorg.core.data.BasicNoteMetadata
import com.thorg.core.data.BasicNoteMetadataFormatter
import com.thorg.core.data.core.Vault
import com.thorg.core.noteName.NoteNameUtil

class BasicNoteMetadataFormatterImpl : BasicNoteMetadataFormatter {
  override fun formatFileInfoFromNoteName(
    noteName: String,
    vault: Vault,
  ): BasicNoteMetadata {
    val fileNameWithoutExtensionLowercase = noteName.lowercase()
    val fileNameWithExtension = "$noteName.md"
    val fullFilePath = "${vault.directory.absoluteNormalizedPathStr}${SimplifiedOS.CURRENT.fileSeparator}$fileNameWithExtension"
    val title = NoteNameUtil.extractDefaultTitle(noteName)

    return BasicNoteMetadata(
      fileNameWithoutExtension = noteName,
      fileNameWithoutExtensionLowercase = fileNameWithoutExtensionLowercase,
      fileNameWithExtension = fileNameWithExtension,
      fullFilePath = fullFilePath,
      title = title,
    )
  }
}
