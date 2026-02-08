package com.thorg.core.visitHistory.integ.visitHistoryFile

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.impl.filePath
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.environment.directories.HomeThorgDirectory
import com.thorg.core.visitHistory.data.UnresolvedPendingVisitEvent
import com.thorg.core.visitHistory.data.VisitAction
import com.thorg.core.visitHistory.impl.VisitHistoryServiceImpl
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.core.visitHistory.integ.testsetup.RecordingCurrentMillisProvider
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ConfigOverrides
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.testsetup.extensions.forTestWorkspace
import com.thorg.visitHistory.extensions.defaultForTests
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.maps.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalKotest::class)
class VisitHistoryFileLocatorIntegTest :
  ThorgKernelDescribeSpec(
    {

      describe(VisitHistoryFileLocatorIntegTest::class.simpleName!!).config(isIntegTestEnabled()) {
        val visitHistoryImpl = kernel.visitHistoryService as VisitHistoryServiceImpl

        val locator = visitHistoryImpl.visitHistoryFileLocator

        it("able to get getVisitFilesByNoteId without throwing exception") {
          val note1 = kernel.testNoteFactory.createTestNote("note-1").note
          val note2 = kernel.testNoteFactory.createTestNote("note-2").note
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          val recordedMillisProvider = RecordingCurrentMillisProvider()

          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(
              path = note1.filePath,
              action = VisitAction.FOCUS,
              timestampMillisSinceEpoch = recordedMillisProvider.getCurrentMillisAndRecord(),
            ),
          )
          delay(1)

          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(
              path = note1.filePath,
              action = VisitAction.UNFOCUS,
              timestampMillisSinceEpoch = recordedMillisProvider.getCurrentMillisAndRecord(),
            ),
          )
          kernel.visitHistoryService.awaitUnfocusWriteCompletion()
          delay(1)

          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(
              path = note2.filePath,
              action = VisitAction.FOCUS,
              timestampMillisSinceEpoch = recordedMillisProvider.getCurrentMillisAndRecord(),
            ),
          )
          delay(1)

          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(
              path = note2.filePath,
              action = VisitAction.UNFOCUS,
              timestampMillisSinceEpoch = recordedMillisProvider.getCurrentMillisAndRecord(),
            ),
          )
          kernel.visitHistoryService.awaitUnfocusWriteCompletion()
          delay(1)

          val byNoteId = locator.getVisitFilesByNoteId(kernel.workspace().getVaults())

          byNoteId shouldHaveSize 2

          // Ensure all events are processed before next test
          kernel.awaitZeroOutstandingEventsWithoutDelay()
        }

        @AnchorPoint("anchor_point.T1TIHEHKkvGh7vIf8mzJpC4k")
        it("Have user visit dir at expected location") {
          val note = kernel.testNoteFactory.createTestNote("note-for-location").note
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          val recordedMillisProvider = RecordingCurrentMillisProvider()

          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(
              path = note.filePath,
              action = VisitAction.FOCUS,
              timestampMillisSinceEpoch = recordedMillisProvider.getCurrentMillisAndRecord(),
            ),
          )
          delay(1)

          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(
              path = note.filePath,
              action = VisitAction.UNFOCUS,
              timestampMillisSinceEpoch = recordedMillisProvider.getCurrentMillisAndRecord(),
            ),
          )

          kernel.visitHistoryService.awaitUnfocusWriteCompletion()

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          val visitFile = kernel.internalObjects().visitHistoryFileLocator.getVisitFile(note)
          val username = kernel.internalObjects().thorgUsername.username

          val testHomeThorgDir =
            HomeThorgDirectory.forTestWorkspace(kernel.workspace().directoryWorkspace).absoluteNormalizedPathStr
          val vaultId = "vaultid_" + kernel.internalObjects().vaultIdProvider.getVaultId(note.vault)
          val machineName = kernel.internalObjects().machineName.name

          visitFile.file.path shouldBe
            filePath(
              testHomeThorgDir,
              "usr",
              username,
              "qc",
              "h",
              "vh2",
              vaultId,
              machineName,
              note.id + ".note_visit_log",
            )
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
                    .withMinVisitHistoryThreshold(0.milliseconds),
              ),
          ),
      ),
  )
