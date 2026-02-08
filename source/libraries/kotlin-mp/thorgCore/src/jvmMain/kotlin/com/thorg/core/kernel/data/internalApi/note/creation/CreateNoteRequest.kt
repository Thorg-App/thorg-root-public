package com.thorg.core.kernel.data.internalApi.note.creation

import com.asgard.core.file.FilePath

/**
 * @param noteName [Note Name](thorg://notes/0j9jbeegeekkgh3facwp5tq): file name without .md extension.
 * @param vaultPath path to the vault where we want to create the note in.
 */
data class CreateNoteRequest(
  val noteName: String,
  val vaultPath: FilePath,
)
