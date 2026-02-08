package com.thorg.core.visitHistory

import com.thorg.core.data.core.Note
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.visitHistory.data.UnresolvedPendingVisitEvent
import com.thorg.core.visitHistory.data.VisitAction
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

suspend fun VisitHistoryService.visitForTest(note: Note) {
  require(
    this.getConfig().minVisitationMillis() == 0L,
  ) {
    "This test extension function requires minVisitationMillis to be 0, while it is [${
      this.getConfig().minVisitationMillis()
    }]"
  }

  // Delay at the beginning to make sure we move the time forward a bit.
  //
  // This is of most importance when we just create a brand-new note since as of now
  // we allow modification time to be used as last visit time if no visits exist.
  // Hence, to make sure our focus time is after the modification time, we delay a bit.
  delay(1)

  this.enqueueUnresolvedEvent(
    UnresolvedPendingVisitEvent(
      note.filePath,
      VisitAction.FOCUS,
      System.currentTimeMillis(),
    ),
  )
  delay(1)

  this.enqueueUnresolvedEvent(
    UnresolvedPendingVisitEvent(
      note.filePath,
      VisitAction.UNFOCUS,
      System.currentTimeMillis(),
    ),
  )
}

suspend fun ThorgKernel.awaitUnfocusWriteCompletionAndKernelToSettle() {
  this.visitHistoryService.awaitUnfocusWriteCompletion()
  this.awaitZeroOutstandingEventsNoMinDelay(20.seconds)
}

/**
 * Focuses a note WITHOUT sending UNFOCUS, leaving it in FOCUS state.
 * Used for testing scenarios that need a note to remain focused.
 *
 * Uses polling to await focus being processed, not blind delay.
 */
suspend fun VisitHistoryService.focusNoteForTestWithoutUnfocus(note: Note) {
  require(this.getConfig().minVisitationMillis() == 0L) {
    "This test extension function requires minVisitationMillis to be 0, while it is [${
      this.getConfig().minVisitationMillis()
    }]"
  }

  // Delay at the beginning to ensure timestamp ordering,
  // similar to the existing visitForTest extension.
  delay(1)

  this.enqueueUnresolvedEvent(
    UnresolvedPendingVisitEvent(
      note.filePath,
      VisitAction.FOCUS,
      System.currentTimeMillis(),
    ),
  )

  // Await until focus is processed using polling (not blind delay).
  // Poll with short delays until focus is observed.
  val maxAttempts = 100
  var attempts = 0
  while (attempts < maxAttempts) {
    val focused = this.getNoteInFocus(1.seconds)
    if (focused?.value == note.id) {
      return
    }
    delay(10)
    attempts++
  }

  throw IllegalStateException("Timed out waiting for note [${note.id}] to be in focus")
}
