package com.thorg.test.integsetup.await.file_change_processed

import com.asgard.core.annotation.SingleUse
import com.asgard.core.file.FilePath
import com.asgard.core.threading.coordination.CountDownLatch
import com.thorg.core.orchestration.events.EventType
import com.thorg.core.orchestration.events.data.StagedEntryProcessedEvent
import com.thorg.core.testutil.getWaitTimeoutForTests
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * This class will count down the calls of [[EventType.StagedEntryProcessed]] events
 * for particular [[FilePath]] and allow to do a blocking wait for all those counts
 * to happen.
 *
 * [[SingleUse]]: Once the expected number of events is reached, this object cannot be reused.
 * */
@SingleUse
class FileChangeProcessedForFileByCountAwaiter(
  private val filePath: FilePath,
  expected: Int,
  private val timeout: Duration = getWaitTimeoutForTests(5.seconds),
) : FileChangeProcessedAwaiter() {
  private val countdownLatch = CountDownLatch(expected)

  suspend fun waitForFileChangeProcessed() {
    countdownLatch.await(timeout)
  }

  override suspend fun fileChangeProcessedHandler(event: StagedEntryProcessedEvent) {
    if (event.processed.filePath == filePath) {
      countdownLatch.countDown()
    }
  }
}
