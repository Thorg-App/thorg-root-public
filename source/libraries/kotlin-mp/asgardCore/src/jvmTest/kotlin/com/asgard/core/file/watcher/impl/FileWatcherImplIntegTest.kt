package com.asgard.core.file.watcher.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.watcher.addNewDirectoriesAndStartWatching
import com.asgard.core.misc.SLA
import com.asgard.core.testTools.out.CommonTestFactory
import com.asgard.testTools.AsgardKoTestRunner
import com.asgard.testTools.awaitility.AsgardAwaitility
import com.asgard.testTools.awaitility.exception.AwaitilityConditionTimeoutException
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.describe_spec.RetryableTestConfig
import com.asgard.testTools.isIntegTestEnabled
import com.asgard.testTools.testPathMaker
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay

fun main(args: Array<String>) {
  AsgardKoTestRunner.run(FileWatcherImplIntegTest::class)
}

@AnchorPoint("anchor_point.fSuq7j4b6RgzzZimmGrBrFss")
class FileWatcherImplIntegTest :
  AsgardDescribeSpec({
    val outFactory = CommonTestFactory.outFactory()
    val out = outFactory.getOutForClass(FileWatcherImplIntegTest::class)

    // Test all watcher implementations that we have as part of integration test.
    val fileWatchersToTest =
      mutableListOf(
        DirectoryWatcherFileWatcherImpl(outFactory),
        // Disabled for now, as we don't use it and it's not as stable under Jenkins.
        //  [Implement Android Specific Tests](thorg://notes/el7eqmw2u8lwbj8fo11qmcc) for  FileWatcherKfswatchImpl
        // FileWatcherKfswatchImpl(...),
      )

    fileWatchersToTest.forEach {
      val fileWatcher = it

      describe("GIVEN directory that is monitored by [${fileWatcher::class}] file watcher")
        .config(enabledIf = { isIntegTestEnabled() }) {
          val watchedDir = testPathMaker().getBrandNewFolderInTmpDir("file_watcher_integ_test")
          watchedDir.mkdirs()
          val preExistingFile = watchedDir.resolve("pre_existing_file.txt")
          preExistingFile.writeText("pre-existing-file-content")

          fileWatchersToTest.add(fileWatcher)

          val eventReceiver = TestEventReceiver(outFactory)
          fileWatcher.addNewDirectoriesAndStartWatching(
            watchedDir,
            callback = eventReceiver::onFileWatcherEvent,
          )

          // File watcher is not guaranteed to catch file changes, hence we retry, to avoid
          // failing the entire release on flakiness of OS file watching.
          //
          // Note: we will want to send events of modifications ourselves to rely
          // as little as possible on OS file watching.
          val retryableTestConfig =
            RetryableTestConfig(
              2,
              listOf(AwaitilityConditionTimeoutException::class),
            )

          itWithRetry(
            testName = "WHEN detecting modification to a pre-existing file THEN should detect it",
            retryableTestConfig = retryableTestConfig,
            testBlock = {
              // Make sure there is no event for the pre-existing file.
              eventReceiver.clear()

              // Modify the pre-existing file.
              preExistingFile.writeText("modified-pre-existing-file-content")
              out.info("Modified pre-existing file ($preExistingFile). Starting to wait to receive event...")

              // Wait for event to appear.
              AsgardAwaitility
                .wait()
                .atMost(SLA.FileWatcher.DetectionAfterSingleFileChange)
                .pollDelay(TestEventReceiver.POLL_DELAY_SINGLE_FILE_CHANGE)
                .until {
                  eventReceiver.containsEventForFile(preExistingFile)
                }
            },
          )

          itWithRetry(
            testName = "WHEN adding a file to the directory THEN the file watcher should detect the file",
            retryableTestConfig = retryableTestConfig,
            testBlock = {
              val newFile = watchedDir.resolve("newly_added_file.txt")

              eventReceiver.containsEventForFile(newFile) shouldBe false

              newFile.writeText("newly-added-file-content")

              // Wait for event to appear.
              AsgardAwaitility
                .wait()
                .atMost(SLA.FileWatcher.DetectionAfterSingleFileAddition)
                .pollDelay(TestEventReceiver.POLL_DELAY_SINGLE_FILE_CHANGE)
                .until {
                  eventReceiver.containsEventForFile(newFile)
                }
            },
          )

          describe("WHEN watcher is closed.") {
            fileWatcher.stopWatching()

            val newFile = watchedDir.resolve("newly_added_file_after_stop.txt")
            newFile.writeText("newly-added-file-content")

            // Give it the same amount of time as we have tested that we can detect the file.
            delay(SLA.FileWatcher.DetectionAfterSingleFileAddition)

            it("THEN should NOT have events for the newly created file") {
              eventReceiver.containsEventForFile(newFile) shouldBe false
            }
          }
        }
    }

    afterSpec {
      // Make sure we stop all the watchers, after the test whether they pass or fail.
      fileWatchersToTest.forEach { it.stopWatching() }
    }
  })
