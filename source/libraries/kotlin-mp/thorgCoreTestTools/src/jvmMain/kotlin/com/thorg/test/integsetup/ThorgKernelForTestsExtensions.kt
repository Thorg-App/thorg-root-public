package com.thorg.test.integsetup

import com.asgard.core.out.OutFactory
import com.asgard.core.threading.awaitable.Awaitable
import com.thorg.core.data.core.Note
import com.thorg.core.visitHistory.data.UnresolvedPendingVisitEvent
import com.thorg.core.visitHistory.data.VisitAction
import com.thorg.test.integsetup.await.file_change_processed.FileChangeProcessedForNoteNameByCountAwaiter
import com.thorg.testsetup.kernelForTest.ThorgKernelForTests
import kotlinx.coroutines.delay

suspend fun ThorgKernelForTests.registerAwaiterForFileProcessedEventOf(
  outFactory: OutFactory,
  noteNameOriginalCase: String,
  howManyEvents: Int = 1,
): Awaitable {
  val awaiter =
    FileChangeProcessedForNoteNameByCountAwaiter(
      outFactory = outFactory,
      expectedNoteName = noteNameOriginalCase,
      howManyEvents,
    )

  this.registerEventListener(awaiter)

  return awaiter
}

suspend fun ThorgKernelForTests.scheduleFocusUnfocusVisitHistoryUsingCurrentTime(note: Note) {
  require(this.visitHistoryService.getConfig().minVisitationMillis() == 0L) {
    "This extension function requires minVisitationMillis to be 0L, but it is currently set to ${
      this.visitHistoryService.getConfig().minVisitationMillis()
    }. Please set it to 0L before using this function. Look at thorg test context and config overrides."
  }

  this.visitHistoryService.enqueueUnresolvedEvent(
    UnresolvedPendingVisitEvent(
      path = note.filePath,
      action = VisitAction.FOCUS,
      timestampMillisSinceEpoch = System.currentTimeMillis(),
    ),
  )

  // Delay be 1 millisecond so timestamp increments.
  delay(1)

  this.visitHistoryService.enqueueUnresolvedEvent(
    UnresolvedPendingVisitEvent(
      path = note.filePath,
      action = VisitAction.UNFOCUS,
      timestampMillisSinceEpoch = System.currentTimeMillis(),
    ),
  )
  this.visitHistoryService.awaitUnfocusWriteCompletion()
}
