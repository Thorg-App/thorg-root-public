package com.thorg.core.data

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.annotation.ThreadSafe
import com.asgard.core.file.File
import com.asgard.core.file.FilePath
import com.thorg.core.data.core.Note

/**
 * [PathToNoteMap](thorg://notes/9qtck3s5xuqortqcqb6z7v9)
 *
 * [[ThreadSafe]] - implementations are expected to be thread safe.
 *
 * TODO-Rename: PathToNoteIndex
 * */
@AnchorPoint("anchor_point.dV72ttsIPJukaObG5cd4KlCy.E")
@ThreadSafe
interface PathToNoteMap {
  /** Returns true when the note exists in this path to note map; false otherwise. */
  suspend fun doesNoteExist(absoluteFilePath: String): Boolean

  suspend fun getNoteForFile(absoluteFilePath: String): Note

  suspend fun getNoteForFile(file: File): Note = getNoteForFile(file.absoluteNormalizedPathStr)

  /** Get the note for absolute file path if the note exists; null otherwise. */
  suspend fun getNoteForFileIfExists(absoluteFilePath: String): Note?

  suspend fun getNoteForFileIfExists(filePath: FilePath): Note? = getNoteForFileIfExists(filePath.absoluteNormalizedPathStr)

  /**
   * Removes all entries currently in the map, if any, and adds entries for all argument notes,
   * using the path at [Note.fullFilePathStr].
   *
   * Returns a reference to the same [PathToNoteMap] for convenience.
   */
  suspend fun setFromNotes(notes: List<Note>): PathToNoteMap

  /**
   * Removes all entries currently in the map, if any, and adds entries for all argument notes.
   *
   * Returns a reference to the same [PathToNoteMap] for convenience.
   */
  suspend fun setFromMap(map: Map<String, Note>): PathToNoteMap

  /**
   * Adds or updates entries for all argument notes, using the path at [Note.fullFilePathStr] as a key.
   */
  suspend fun upsertNotes(notes: List<Note>)

  suspend fun removeNotesByFilePath(absoluteFilePaths: List<String>): List<Note>

  suspend fun removeNotesByFilePathsTyped(filePaths: List<FilePath>): List<Note> =
    removeNotesByFilePath(
      filePaths.map {
        it.absoluteNormalizedPathStr
      },
    )

  suspend fun getNotes(): List<Note>
}
