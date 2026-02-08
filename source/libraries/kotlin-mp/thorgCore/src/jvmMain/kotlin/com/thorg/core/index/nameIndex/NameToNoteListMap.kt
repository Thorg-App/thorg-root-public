package com.thorg.core.index.nameIndex

import com.asgard.core.annotation.NotThreadSafe
import com.asgard.core.serialization.AsgardSerializable
import com.thorg.core.data.core.Note
import com.thorg.core.index.nameIndex.NameToNoteListMap.Companion.WHY_NOT_THREAD_SAFE

@NotThreadSafe(WHY_NOT_THREAD_SAFE)
interface NameToNoteListMap : AsgardSerializable {
  companion object {
    const val WHY_NOT_THREAD_SAFE =
      "We want to synchronize access across multiple NameToNoteListMap instances. "
  }

  /**
   * Put the given notes into the index under the given key.
   * Replaces an existing note list at that key.
   */
  fun put(
    noteNameLowercase: String,
    notes: MutableList<Note>,
  )

  /**
   * returns the note list at the given key, or null if no such key exists.
   */
  fun get(noteNameLowercase: String?): MutableList<Note>?

  /**
   * Returns the note list at the given key, or, if no such key exists, inserts the default at that
   * key and returns it.
   */
  fun getOrPut(
    noteNameLowercase: String,
    default: MutableList<Note>,
  ): MutableList<Note>

  /**
   * Returns all of the note names that are keys in this index.
   */
  fun getNoteNameKeys(): Set<String>

  fun size(): Int

  fun remove(noteNameLowercase: String)

  fun valuesFlattened(): List<Note>
}
