package com.thorg.core.markdown.shallowParse.data

import com.asgard.core.file.File

/**
 * This allows to carry arbitrary metadata with the File through the
 * parsing logic and get back [[NoteAndMetadata]] when we parse the file. */
data class FileAndMetadata<TMetadata>(
  val file: File,
  val metadata: TMetadata,
)
