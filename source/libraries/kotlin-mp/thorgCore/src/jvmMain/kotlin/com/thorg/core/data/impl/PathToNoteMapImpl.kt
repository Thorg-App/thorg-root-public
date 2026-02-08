package com.thorg.core.data.impl

import com.asgard.core.annotation.ThreadSafe
import com.asgard.core.exception.surface.DidNotFindNoteForPathException
import com.asgard.core.file.impl.filePath
import com.thorg.core.data.PathToNoteMap
import com.thorg.core.data.core.Note
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// TODO: consider adding replaceAll method and not having to be concerned about
//  locking at this level of abstraction.
@ThreadSafe("Uses mutex to ensure thread safety.")
class PathToNoteMapImpl : PathToNoteMap {
  private val fileToNoteMap = mutableMapOf<String, Note>()
  private val mutex = Mutex()

  override suspend fun doesNoteExist(absoluteFilePath: String): Boolean =
    mutex.withLock {
      fileToNoteMap.containsKey(absoluteFilePath)
    }

  override suspend fun getNoteForFile(absoluteFilePath: String): Note =
    mutex.withLock {
      val nullableNote = fileToNoteMap[absoluteFilePath]

      if (nullableNote == null) {
        throw DidNotFindNoteForPathException(filePath(absoluteFilePath))
      }

      return nullableNote
    }

  override suspend fun getNoteForFileIfExists(absoluteFilePath: String): Note? =
    mutex.withLock {
      fileToNoteMap[absoluteFilePath]
    }

  override suspend fun setFromNotes(notes: List<Note>): PathToNoteMap =
    mutex.withLock {
      fileToNoteMap.clear()
      fileToNoteMap.putAll(notes.associateBy { it.fullFilePathStr!! })
      this
    }

  override suspend fun setFromMap(map: Map<String, Note>): PathToNoteMap =
    mutex.withLock {
      fileToNoteMap.clear()
      fileToNoteMap.putAll(map)
      this
    }

  override suspend fun upsertNotes(notes: List<Note>) =
    mutex.withLock {
      notes.forEach { note ->
        fileToNoteMap[note.fullFilePathStr!!] = note
      }
    }

  override suspend fun removeNotesByFilePath(absoluteFilePaths: List<String>): List<Note> =
    mutex.withLock {
      absoluteFilePaths
        .asSequence()
        .map { filePath -> fileToNoteMap.remove(filePath) }
        // We don't expect to remove file paths that are not accounted in the map, but if we
        // do receive delete events for notes that we don't know about in path->note map,
        // there is not much we can do with them, and we currently presume they are not in
        // other indexes either.
        .filterNotNull()
        .toList()
    }

  override suspend fun getNotes(): List<Note> =
    mutex.withLock {
      fileToNoteMap.values.toList()
    }
}
