package com.thorg.core.visitHistory.integ.visitHistoryService

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.core.MachineName
import com.thorg.core.visitHistory.data.UnresolvedPendingVisitEvent
import com.thorg.core.visitHistory.data.VisitAction.FOCUS
import com.thorg.core.visitHistory.data.VisitAction.UNFOCUS
import com.thorg.core.visitHistory.impl.VisitHistoryServiceImpl
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.core.visitHistory.integ.testsetup.RecordingCurrentMillisProvider
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ConfigOverrides
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.visitHistory.extensions.defaultForTests
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Suppress("ClassName")
@OptIn(ExperimentalKotest::class)
class VisitHistoryService_SimpleFocusUnfocusBackToBackSent_IntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(VisitHistoryService_SimpleFocusUnfocusBackToBackSent_IntegTest::class)

      describe(VisitHistoryService_SimpleFocusUnfocusBackToBackSent_IntegTest::class.simpleName!!).config(isIntegTestEnabled()) {

        val locator =
          (kernel.visitHistoryService as VisitHistoryServiceImpl).visitHistoryFileLocator

        describe("Simple tests of being able to write and read visit history") {
          val note1 = kernel.testNoteFactory.createTestNote("note-1").note
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          locator.machineName = MachineName("test-machine-id-1")

          val recordedMillisProvider = RecordingCurrentMillisProvider()

          // First pair on machine 1
          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(
              path = note1.filePath,
              action = FOCUS,
              timestampMillisSinceEpoch = recordedMillisProvider.getCurrentMillisAndRecord(),
            ),
          )
          delay(1)

          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(
              path = note1.filePath,
              action = UNFOCUS,
              timestampMillisSinceEpoch = recordedMillisProvider.getCurrentMillisAndRecord(),
            ),
          )
          kernel.visitHistoryService.awaitUnfocusWriteCompletion()
          delay(1)

          locator.machineName = MachineName("test-machine-id-2")

          // Second pair on machine 2
          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(
              path = note1.filePath,
              action = FOCUS,
              timestampMillisSinceEpoch = recordedMillisProvider.getCurrentMillisAndRecord(),
            ),
          )
          delay(1)

          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(
              path = note1.filePath,
              action = UNFOCUS,
              timestampMillisSinceEpoch = recordedMillisProvider.getCurrentMillisAndRecord(),
            ),
          )
          kernel.visitHistoryService.awaitUnfocusWriteCompletion()
          delay(1)

          // Third pair on machine 2
          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(
              path = note1.filePath,
              action = FOCUS,
              timestampMillisSinceEpoch = recordedMillisProvider.getCurrentMillisAndRecord(),
            ),
          )
          delay(1)

          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(
              path = note1.filePath,
              action = UNFOCUS,
              timestampMillisSinceEpoch = recordedMillisProvider.getCurrentMillisAndRecord(),
            ),
          )
          kernel.visitHistoryService.awaitUnfocusWriteCompletion()

          delay(1)

          describe("WHEN we read all the pairs") {
            val bundle = kernel.visitHistoryService.getAllVisitEventsForUser(kernel.workspace().getVaults())

            it("validate that there is right number of pairs") {
              // 3 pairs (each FOCUS+UNFOCUS becomes 1 pair)
              bundle.pairsForNote[note1.id]!! shouldHaveSize 3
            }

            it("validate that the pairs have correct focus timestamps in order") {
              val pairs = bundle.pairsForNote[note1.id]!!
              val focusTimestamps = pairs.map { it.focusTimestampMillis }
              // Every other recorded timestamp is a focus (0, 2, 4)
              focusTimestamps shouldBe listOf(
                recordedMillisProvider.recordedMillis[0],
                recordedMillisProvider.recordedMillis[2],
                recordedMillisProvider.recordedMillis[4],
              )
            }
          }
        }
      }
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTest(
        thorgTestContext =
          ThorgTestContext(
            configOverrides =
              ConfigOverrides(
                visitationHistoryConfig =
                  VisitationHistoryConfigImpl
                    .defaultForTests()
                    .withMinVisitHistoryThreshold(1.milliseconds),
              ),
          ),
      ),
  )
