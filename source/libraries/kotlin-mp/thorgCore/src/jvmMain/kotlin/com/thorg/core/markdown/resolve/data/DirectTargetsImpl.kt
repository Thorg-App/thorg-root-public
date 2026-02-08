package com.thorg.core.markdown.resolve.data

import com.thorg.core.data.core.Note
import com.thorg.core.data.core.NoteId
import com.thorg.core.index.NoteIdIndex

interface DirectTargets {
  fun ids(): Set<NoteId>

  fun size(): Int

  suspend fun notes(noteIdIndex: NoteIdIndex): List<Note>

  fun containsId(id: NoteId): Boolean

  fun contains(targetNote: Note): Boolean
}

class DirectTargetsImpl(
  private val ids: Set<NoteId>,
) : DirectTargets {
  override fun ids() = ids

  override fun containsId(id: NoteId): Boolean = ids.contains(id)

  override fun contains(targetNote: Note): Boolean = containsId(targetNote.id)

  override fun size(): Int = ids.size

  override suspend fun notes(noteIdIndex: NoteIdIndex): List<Note> = noteIdIndex.getByIdOrThrow(ids)

  override fun toString(): String = "DirectTargetsImpl(targets=${this.ids()})"
}
