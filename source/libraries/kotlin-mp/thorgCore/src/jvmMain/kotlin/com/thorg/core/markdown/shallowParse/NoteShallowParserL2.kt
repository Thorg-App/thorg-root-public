package com.thorg.core.markdown.shallowParse

import com.asgard.core.file.File
import com.thorg.core.data.core.Note
import com.thorg.core.data.core.Vault
import com.thorg.core.markdown.shallowParse.data.FileAndMetadata
import com.thorg.core.markdown.shallowParse.data.ShallowParsedResult

/**
 * [NoteShallowParserL2]
 * - Under [NoteShallowParserL3VaultAware]
 * - On top of [NoteShallowParserL1]
 * */
interface NoteShallowParserL2 {
  suspend fun shallowParse(
    vault: Vault
  ): List<Note>

  suspend fun shallowParse(
    vault: Vault,
    files: List<File>,
  ): List<Note>

  /** Quick parse with pass through of metadata. */
  suspend fun <T> shallowParseWithPassthrough(
    vault: Vault,
    filesAndMetadata: List<FileAndMetadata<T>>,
  ): List<ShallowParsedResult<T>>
}
