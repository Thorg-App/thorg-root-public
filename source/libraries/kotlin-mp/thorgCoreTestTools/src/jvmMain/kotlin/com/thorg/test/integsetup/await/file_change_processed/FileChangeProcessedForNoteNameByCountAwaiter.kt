package com.thorg.test.integsetup.await.file_change_processed

import com.asgard.core.annotation.SingleUse
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.OutFactory
import com.asgard.core.threading.awaitable.Awaitable
import com.asgard.core.threading.coordination.CountDownLatch
import com.thorg.core.data.impl.NoteUtil
import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.StagedEntryProcessedEvent
import com.thorg.core.orchestration.events.data.ProcessingType
import com.thorg.core.testutil.getWaitTimeoutForTests
import com.thorg.testsetup.describe_spec.AwaitingEventListener
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * This class will count down the calls of [[EventType.StagedEntryProcessed]] events
 * that have [[ProcessingType.PROCESSED]] for particular note name and allow to do a
 * blocking wait for all those counts to happen.
 *
 * [[SingleUse]]: Once the expected number of events is reached, this object cannot be reused.
 * */
@SingleUse
class FileChangeProcessedForNoteNameByCountAwaiter(
  private val outFactory: OutFactory,
  private val expectedNoteName: String,
  howManyEvents: Int,
  private val timeout: Duration = getWaitTimeoutForTests(5.seconds),
) : FileChangeProcessedAwaiter(),
  Awaitable,
  AwaitingEventListener {
  private val out = outFactory.getOutForClass(FileChangeProcessedForNoteNameByCountAwaiter::class)
  private val countdownLatch = CountDownLatch(howManyEvents)

  override suspend fun fileChangeProcessedHandler(event: StagedEntryProcessedEvent) {
    if (event.processingType != ProcessingType.PROCESSED) {
      out.debug("ignoring_event_due_to_processing_type") {
        listOf(
          Val(event, ValType.EVENT),
        )
      }

      return
    }

    val filePath = event.processed.filePath

    val actualNoteName = NoteUtil.extractNoteNameFromFilePath(filePath)

    if (actualNoteName == expectedNoteName) {
      countdownLatch.countDown()
    }
  }

  override suspend fun _protectedAwait() {
    countdownLatch.await(timeout)
  }
}
