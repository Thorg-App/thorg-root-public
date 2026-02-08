package com.thorg.core.index

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.core.threading.collections.MutableSynchronizedMap
import com.thorg.core.data.core.FocusedNoteId
import com.thorg.core.data.core.Note
import com.thorg.core.index.data.IndexUpdateRequest
import com.thorg.core.index.nameIndex.StubChanges

/**
 * [NoteIdIndex](thorg://notes/ouzye6vjtp9o8ujrtz3uyqk)
 *
 * Retrieves [[com.thorg.core.data.core.Note]] objects by their
 * [id](thorg://notes/5wq691vs7bkjf59xd629c3l). */
@AnchorPoint("anchor_point.WoRkld80TS3xQkEhHyeWzE5X")
interface NoteIdIndex {
  /**
   * Retrieves by exact note id.
   *
   * If there are multiple notes with clashing note ids only one
   * will be retrieved. Null when no note matches the note id. */
  suspend fun getById(noteId: String): Note?

  suspend fun getByIdOrThrow(noteIds: Collection<String>): List<Note> = noteIds.map { getByIdOrThrow(it) }

  suspend fun getByIdOrThrow(noteId: String): Note

  suspend fun update(
    indexUpdateRequest: IndexUpdateRequest,
    stubChanges: StubChanges,
  )

  suspend fun toMap(): Map<String, Note>

  suspend fun size(): Int
}

class NoteIdIndexImpl : NoteIdIndex {
  private val noteIdToNoteMap: MutableSynchronizedMap<String, Note> = MutableSynchronizedMap()

  override suspend fun getById(noteId: String): Note? = noteIdToNoteMap.get(noteId)

  override suspend fun toMap(): Map<String, Note> = noteIdToNoteMap.toMap()

  override suspend fun size(): Int = noteIdToNoteMap.size()

  override suspend fun getByIdOrThrow(noteId: String): Note {
    val note = getById(noteId)

    if (note == null) {
      throw AsgardBaseException(
        "Did not find note id.",
        Val(noteId, ValType.NOTE_ID),
        Val(noteIdToNoteMap.size(), ValType.NOTE_COUNT, "total_note_count"),
      )
    }

    return note
  }

  override suspend fun update(
    indexUpdateRequest: IndexUpdateRequest,
    stubChanges: StubChanges,
  ) {
    noteIdToNoteMap.removeAll(indexUpdateRequest.deletedNoteIDs)
    noteIdToNoteMap.removeAll(stubChanges.deletedStubs.map { it.id })

    noteIdToNoteMap.putAll(indexUpdateRequest.addedOrModifiedNotes.map { it.id to it })
    noteIdToNoteMap.putAll(stubChanges.addedStubs.map { it.id to it.note })
  }
}

suspend fun NoteIdIndex.getById(focusedNoteId: FocusedNoteId): Note? {
  return this.getById(focusedNoteId.value)
}