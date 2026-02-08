package com.asgard.core.file.watcher.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.watcher.addNewDirectoriesAndStartWatching
import com.asgard.core.misc.SLA
import com.asgard.testTools.AsgardKoTestRunner
import com.asgard.testTools.awaitility.AsgardAwaitility
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isLoadTestEnabled
import com.asgard.testTools.testPathMaker
import io.kotest.assertions.withClue
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe

fun main(args: Array<String>) {
  AsgardKoTestRunner.run(DirectoryWatcherFileWatcherImplLoadTest::class)
}

/** [[SLA.FileWatcher.batchDetectionSLA]] */
@OptIn(ExperimentalKotest::class)
@AnchorPoint("anchor_point.qG3DDECJ7GOXsfaqN5Nj7FQY")
class DirectoryWatcherFileWatcherImplLoadTest :
  AsgardDescribeSpec({
    val out = outFactory.getOutForClass(DirectoryWatcherFileWatcherImplLoadTest::class)
    val fileWatcher = DirectoryWatcherFileWatcherImpl(outFactory)

    afterSpec {
      fileWatcher.close()
    }

    describe("GIVEN directory that is monitored by file watcher")
      .config(enabledIf = { isLoadTestEnabled() }) {
        withClue("ActiveDirectoryWatcherCounter should be 0, as previous tests should have closed previous watchers.") {
          ActiveDirectoryWatcherCounter.getActiveCount() shouldBe 0
        }

        val watchedDirectory =
          testPathMaker().getBrandNewFolderInTmpDir("file_watcher_load_test_watched_dir", mkdirs = true)

        val eventReceiver = TestEventReceiver(outFactory)
        fileWatcher.addNewDirectoriesAndStartWatching(
          watchedDirectory,
          callback = eventReceiver::onFileWatcherEvent,
        )

        SLA.FileWatcher.batchDetectionSLA.forEach { sla ->
          run {
            it(
              "WHEN adding batch of howManyFiles=[${sla.howManyFiles}] THEN file watcher should detect all files under ${sla.howLongToWaitFor}",
            ) {
              eventReceiver.clear()

              val stagingDirectory =
                testPathMaker().getBrandNewFolderInTmpDir("file_watcher_load_test_staging_dir", mkdirs = true)

              val stagingFiles =
                (0..sla.howManyFiles)
                  .map { i ->
                    val newFile = stagingDirectory.resolve("file_${i}_out_of_${sla.howManyFiles}.txt")
                    newFile.writeText("newly-added-file-content")
                    newFile
                  }.toList()

              // Move the files to the watched directory, Move is expected to be faster
              // than copy or new write.
              val movedFiles =
                stagingFiles
                  .map {
                    it.moveTo(watchedDirectory)
                  }.toList()

              val stampMillis = System.currentTimeMillis()

              AsgardAwaitility
                .wait()
                .atMost(sla.howLongToWaitFor)
                .pollDelay(TestEventReceiver.POLL_DELAY_LARGE_BATCH)
                .onUntilWaitFailure {
                  out.error(
                    "Failed to detect all files in time, we only detected ${
                      eventReceiver.getReceivedEvents().map { it.filePath.absoluteNormalizedPathStr }.distinct().size
                    } out of ${sla.howManyFiles} files.",
                  )
                }.until {
                  eventReceiver.containsEventForFiles(movedFiles)
                }

              out.info(
                "All ${sla.howManyFiles} files detected under sla=[${sla.howLongToWaitFor}]. Actual detection time ${System.currentTimeMillis() - stampMillis}ms",
              )
            }
          }
        }
      }
  })
