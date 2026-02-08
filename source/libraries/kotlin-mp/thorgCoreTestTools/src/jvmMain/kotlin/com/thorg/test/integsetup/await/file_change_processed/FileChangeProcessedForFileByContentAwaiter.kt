package com.thorg.test.integsetup.await.file_change_processed

import com.asgard.core.annotation.SingleUse
import com.asgard.core.file.FilePath
import com.asgard.core.threading.coordination.CountDownLatch
import com.thorg.core.orchestration.events.EventType
import com.thorg.core.index.fileChangeProcessor.data.IndexIntent
import com.thorg.core.orchestration.events.data.StagedEntryProcessedEvent
import com.thorg.core.testutil.getWaitTimeoutForTests
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** For now all we will support is contains matching. */
enum class AwaiterTypeOfContentMatch {
  /**
   * Checks whether the markdown in the event CONTAINS the expected text. */
  CONTAINS,
}

/**
 * Will listen for [[EventType.StagedEntryProcessed]]
 *
 * Will wait for particular [[FilePath]] to have particular markdown
 * content in the processed event.
 *
 * @param filePath the file path to listen for.
 * @param expectedMarkdownContent the expected markdown content.
 * @param typeOfContentMatch how to match the content.
 * @param timeout how long to wait for the event before timing out.
 * */
@SingleUse
class FileChangeProcessedForFileByContentAwaiter(
  private val filePath: FilePath,
  private val expectedMarkdownContent: String,
  private val typeOfContentMatch: AwaiterTypeOfContentMatch = AwaiterTypeOfContentMatch.CONTAINS,
  private val timeout: Duration = getWaitTimeoutForTests(5.seconds),
) : FileChangeProcessedAwaiter() {
  private val countdownLatch = CountDownLatch(1)

  suspend fun waitForEventToHaveHadExpectedMarkdownContent() {
    countdownLatch.await(timeout)
  }

  override suspend fun fileChangeProcessedHandler(event: StagedEntryProcessedEvent) {
    if (
      event.processed.filePath == filePath &&
      event.processed.intent == IndexIntent.TO_INDEX
    ) {
      when (typeOfContentMatch) {
        AwaiterTypeOfContentMatch.CONTAINS -> {
          if (event.note!!.markdownContentRaw().contains(expectedMarkdownContent)) {
            countdownLatch.countDown()
          }
        }
      }
    }
  }
}
