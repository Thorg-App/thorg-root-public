package com.thorg.core.data

import com.thorg.core.data.core.Vault
import com.thorg.core.noteName.NoteNameUtil

data class BasicNoteMetadata(
  val fileNameWithoutExtension: String,
  val fileNameWithoutExtensionLowercase: String,
  val fileNameWithExtension: String,
  val fullFilePath: String,
  val title: String,
  /**  #optimization-candidate: Can potentially lazily parse parent note names as needed rather
   * than taking each eagerly. As of writing, (see https://gitlab.com/vintrin/thorg-root/-/merge_requests/230),
   * This is unhelpful because this is only used by [com.thorg.core.data.impl.NewNoteFactoryImpl], which
   * references the `parentNoteNameLowercase` field immediately after object creation. >*/
  val parentNoteNameLowercase: String? = NoteNameUtil.generateParentNoteName(fileNameWithoutExtensionLowercase),
)

/**
 * Responsible for constructing frontmatter info which can be inferred from the note name.
 */
interface BasicNoteMetadataFormatter {
  fun formatFileInfoFromNoteName(
    noteName: String,
    vault: Vault,
  ): BasicNoteMetadata
}
