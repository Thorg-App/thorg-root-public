package com.thorg.core.visitHistory.integ.testsetup

import com.thorg.core.data.core.Note
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.visitHistory.data.UnresolvedPendingVisitEvent
import com.thorg.core.visitHistory.data.VisitAction
import kotlinx.coroutines.delay

class EventEnqueuerHelper(
  val kernel: ThorgKernel,
  val recordingCurrentMillisProvider: RecordingCurrentMillisProvider,
) {
  suspend fun enqueue_FOCUS(
    note: Note,
    delayForFocusedNoteToChange: Boolean = false,
  ): Long {
    val enqueueVisitEvent =
      enqueueVisitEvent(
        note,
        VisitAction.FOCUS,
      )

    if (delayForFocusedNoteToChange) {
      // takes time for focused note to propagate through the channels.
      delay(10)
    }

    return enqueueVisitEvent
  }

  suspend fun enqueue_UNFOCUS_withAwait(note: Note): Long =
    enqueueVisitEvent(
      note,
      VisitAction.UNFOCUS,
      shouldAwaitOnUnfocus = true,
    )

  suspend fun enqueue_UNFOCUS_noAwait(note: Note): Long =
    enqueueVisitEvent(
      note,
      VisitAction.UNFOCUS,
      shouldAwaitOnUnfocus = false,
    )

  suspend fun enqueueVisitEvent(
    note: Note,
    action: VisitAction,
    shouldAwaitOnUnfocus: Boolean = true,
  ): Long {
    val currentMillis = recordingCurrentMillisProvider.getCurrentMillisAndRecord()
    kernel.visitHistoryService.enqueueUnresolvedEvent(
      UnresolvedPendingVisitEvent(
        path = note.filePath,
        action = action,
        timestampMillisSinceEpoch = currentMillis,
      ),
    )

    if (action == VisitAction.UNFOCUS && shouldAwaitOnUnfocus) {
      kernel.visitHistoryService.awaitUnfocusWriteCompletion()
    }

    delay(1)

    return currentMillis
  }

  companion object {
    fun forKernel(kernel: ThorgKernel): EventEnqueuerHelper =
      EventEnqueuerHelper(
        kernel = kernel,
        recordingCurrentMillisProvider = RecordingCurrentMillisProvider(),
      )
  }
}
