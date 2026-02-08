package com.thorg.core.index.fileChangeProcessor.edgeCase

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.watcher.FakeFileWatcherFactory
import com.thorg.core.index.fileChangeProcessor.data.IndexIntent
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.markdown.shallowParse.impl.FILE_WAS_YANKED_LOG_MESSAGE
import com.thorg.core.mutate.impl.emitFileModified
import com.thorg.core.testExtensions.createNewNote
import com.thorg.core.testing.chaos.ChaosSnail.InteractionPoint.BackgroundFileChangeProcessorCoroutineInLoopPreSingleRun
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.testsetup.chaos.BlockAllowsReReleaseSnail
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration.Companion.seconds

private val latchSnail = BlockAllowsReReleaseSnail()

/** [Edge-Case: file-change-event-received-but-file-deleted-by-the-time-we-parse](thorg://notes/80acj1at1t8q3tgtm4zbg7g) */
@AnchorPoint("anchor_point.iouz2sy6SbwOMCktsDsYP3sE")
@OptIn(ExperimentalKotest::class)
class FileChangeProcessorEdgeCaseFileDeletedAfterModifyEventIntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(FileChangeProcessorEdgeCaseFileDeletedAfterModifyEventIntegTest::class)

      describe(FileChangeProcessorEdgeCaseFileDeletedAfterModifyEventIntegTest::class.simpleName!!).config(isIntegTestEnabled()) {

        describe("GIVEN one-note that we will focus on in this test") {
          val note1 = kernel.createNewNote("note1")

          describe("AND kernel has settled, (processed all events)") {
            // AWAIT for
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            // Sanity check that we can search
            kernel.asserter.assertSearchableById(note1)
            // validate that we are sea

            describe("WHEN we block the background file processing.") {
              // Now block the snail, no more file processing
              latchSnail.block(BackgroundFileChangeProcessorCoroutineInLoopPreSingleRun)

              describe("AND send modify event") {
                kernel.fileChangesEventEmitter.emitFileModified(note1)

                it("Wait for staging area to receive the event.") {
                  withTimeout(1.seconds) {
                    while (kernel.internalObjects().stagingArea.isEmpty()) {
                      delay(1)
                    }
                  }
                }

                it("validate that staging area has the modify event for our note in it") {
                  val entry = kernel.internalObjects().stagingArea.toMap()[note1.filePath.absoluteNormalizedPathStr]
                  entry!!.isExplicit shouldBe true
                  entry!!.intent shouldBe IndexIntent.TO_INDEX
                }

                // Now that staging area has received the event we can do something more interesting
                // we are going to delete the file, so when we unblock the processing the file with
                // 'modify-event' will already be deleted.
                //
                // We are going to do it silently so we don't send events, and we have turned off
                // the file-watcher in this test context, so there will be no other events sent
                // for this file.
                describe("NOW that staging area has modify-event let's silently delete the file") {
                  note1.file.delete()

                  it("sanity check that no new events are in event system, as we should have not generated any with silent deletion") {
                    kernel.internalObjects().eventSystem.areThereEventsThatHaveNotBeenHandedOffToListeners() shouldBe false
                  }

                  it("validate that staging area still has the modify event for our note in it") {
                    val entry = kernel.internalObjects().stagingArea.toMap()[note1.filePath.absoluteNormalizedPathStr]
                    entry!!.isExplicit shouldBe true
                    entry!!.intent shouldBe IndexIntent.TO_INDEX
                  }

                  it("clear log lines prior to release") {
                    clearOutLines()
                  }

                  describe("FINALLY let's unblock the snail, and allow processing to occur.") {
                    latchSnail.releaseAllInteractionPoints()

                    kernel.awaitZeroOutstandingEventsWithoutDelay()

                    it("the note should NOT be in index anymore") {
                      kernel.asserter.assertNotSearchableById(note1)
                    }

                    it("log lines should have expected statement") {
                      val filtered =
                        testOutManager
                          .accumulatedLines()
                          .filter { it.toString().contains(FILE_WAS_YANKED_LOG_MESSAGE) }
                          .filter { it.toString().contains(note1.fileName) }

                      if (filtered.size != 1) {
                        throw AssertionError(
                          "Expected exactly one log line with message [$FILE_WAS_YANKED_LOG_MESSAGE] " +
                            "for file [${note1.filePath.absoluteNormalizedPathStr}], " +
                            "but found [${filtered.size}] lines. filtered_lines=[${filtered.joinToString("\n")}], all_accumulated_lines=[${
                              testOutManager.accumulatedLines().joinToString("\n")
                            }]",
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      afterSpec {
        // Maked sure we release the latch to allow things to close down.
        latchSnail.releaseAllInteractionPoints()
      }
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTest(
        thorgTestContext =
          ThorgTestContext(
            // TURN OFF: file watching, so that we have control over events that emitted.
            fileWatcherFactory = FakeFileWatcherFactory(),
            chaosSnail = latchSnail,
          ),
      ),
  )
