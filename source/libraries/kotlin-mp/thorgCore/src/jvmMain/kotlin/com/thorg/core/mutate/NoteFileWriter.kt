package com.thorg.core.mutate

import com.asgard.core.file.File
import com.asgard.core.file.FilePath
import com.thorg.core.data.core.Note

/**
 * Responsible for taking a note and writing it to a file.
 */
interface NoteFileWriter {
  fun writeToFile(note: Note): File
  fun writeToFile(note: Note, destination: FilePath): File

  fun updateNoteContentAndWriteToFile(
    note: Note,
    newMarkdownContent: String,
  ): File

}
