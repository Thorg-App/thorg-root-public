package com.thorg.core.visitHistory.impl.processing.resolved

import com.asgard.core.lifecycle.AsgardCloseable
import com.asgard.core.threading.awaitable.Awaitable
import com.thorg.core.data.core.FocusedNoteId
import com.thorg.core.data.core.NoteId
import com.thorg.core.visitHistory.data.ResolvedPendingVisitEvent
import kotlin.time.Duration

interface ResolvedPendingVisitEventProcessor : AsgardCloseable {
  /**
   * Returns [Awaitable] handle to pre-write job or [Awaitable.NO_OP] if there isn't
   * a prewrite job after this function completes. */
  suspend fun enqueuePending(resolvedPendingVisitEvent: ResolvedPendingVisitEvent)

  /**
   *  Awaits any pending UNFOCUS writes to complete. If there is NO UNFOCUS events pending,
   *  this method will wait for UNFOCUS to appear which would allow the buffer to drain.
   *
   *  @param timeout Maximum time to wait for completion
   *  */
  suspend fun awaitUnfocusWriteCompletion(timeout: Duration)

  fun getFocusedNoteId(): FocusedNoteId?

  /**
   * Removes all pending events from buffer for the given note ID.
   */
  suspend fun dropEventsForNoteId(noteId: String)

  companion object {
    val BUFFER_MILLIS_ON_TOP_OF_DELAY_FOR_JOB_TO_FINISH = 500L
  }
}
