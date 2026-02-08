package com.thorg.core.orchestration.events.data

import com.thorg.core.data.core.NoteId
import com.thorg.core.orchestration.events.EventType
import kotlinx.serialization.Serializable

/**
 * Emitted when the focused note changes.
 *
 * This event is emitted in two scenarios:
 * 1. Focus changes from no note to a note (previousNoteId = null)
 * 2. Focus changes from one note to another (previousNoteId = previous note's ID)
 *
 * Note: This event is NOT emitted when:
 * - Focus is lost (unfocus without new focus) - that's just normal unfocus
 * - The same note receives repeated focus events (no change)
 */
@Serializable
class FocusedNoteChangedEvent(
  /**
   * The ID of the previously focused note, or null if there was no note in focus.
   */
  val previousNoteId: NoteId?,
  /**
   * The ID of the newly focused note.
   */
  val newNoteId: NoteId,
  /**
   * Where the focus action originated from.
   *
   * TODO: Pass actual origin from client once client-side tracking is implemented.
   */
  val origin: FocusActionOrigin = FocusActionOrigin.VSCodeHostEditor,
) : Event(EventType.FocusedNoteChanged)
