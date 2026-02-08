package com.thorg.core.visitHistory.integ.visitHistoryService.minVisitThreshold

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.file.watcher.FakeFileWatcherFactory
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.visitHistory.data.UnresolvedPendingVisitEvent
import com.thorg.core.visitHistory.data.VisitAction
import com.thorg.core.visitHistory.data.VisitAction.FOCUS
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.core.visitHistory.integ.extensions.getPairsForNoteForCurrentUser
import com.thorg.core.visitHistory.integ.testsetup.RecordingCurrentMillisProvider
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ConfigOverrides
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay

private val minVisitationThresholdMillis: Long = 250L

/**
 * [Min Visitation Threshold (Internal)](thorg://notes/wr1mno0raiiokyezhgo3tom)
 *
 * Also see [VisitHistory_MinVisitedThreshold_InCloseVicinityToCreate_IntegTest]
 *
 * NOTE: this test will override visit history configuration.
 * */
@Suppress("ClassName")
@AnchorPoint("anchor_point.lyEiwGUZuDycOXh1mIyaizrs.E")
@OptIn(ExperimentalKotest::class)
class VisitHistory_MinVisitedThreshold_Default_IntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(VisitHistory_MinVisitedThreshold_Default_IntegTest::class)

      describe("Min-visitation time regular threshold testing").config(isIntegTestEnabled()) {

        it("WHEN the note got unfocus event before min visitation threshold was up THEN we should not record the pair") {
          val note1 = kernel.testNoteFactory.createTestNote("too-quick-unfocus").note
          val recordedMillisProvider = RecordingCurrentMillisProvider()

          // We should not await on the result here as that will force the event to
          // wait until pre-write job is finished.
          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(
              note1.filePath,
              action = FOCUS,
              timestampMillisSinceEpoch = recordedMillisProvider.getCurrentMillisAndRecord(),
            ),
          )
          delay(10)
          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(
              note1.filePath,
              action = VisitAction.UNFOCUS,
              timestampMillisSinceEpoch = recordedMillisProvider.getCurrentMillisAndRecord(),
            ),
          )
          kernel.visitHistoryService.awaitUnfocusWriteCompletion()
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          kernel.getPairsForNoteForCurrentUser(note1.id).shouldBeEmpty()
        }

        describe("WHEN different note got FOCUS event before min visitation threshold was up ") {
          val note1 = kernel.testNoteFactory.createTestNote("note-with-focus").note
          val note2 = kernel.testNoteFactory.createTestNote("note-to-switch-to").note
          val recordedMillisProvider = RecordingCurrentMillisProvider()

          // We should not await on the result here as that will force the event to
          // wait until pre-write job is finished.
          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(
              note1.filePath,
              action = FOCUS,
              timestampMillisSinceEpoch = recordedMillisProvider.getCurrentMillisAndRecord(),
            ),
          )
          delay(100)
          val note2FocusTime = recordedMillisProvider.getCurrentMillisAndRecord()
          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(
              note2.filePath,
              action = FOCUS,
              timestampMillisSinceEpoch = note2FocusTime,
            ),
          )
          delay(minVisitationThresholdMillis * 2)
          val note2UnfocusTime = recordedMillisProvider.getCurrentMillisAndRecord()
          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(
              note2.filePath,
              action = VisitAction.UNFOCUS,
              timestampMillisSinceEpoch = note2UnfocusTime,
            ),
          )
          kernel.visitHistoryService.awaitUnfocusWriteCompletion()
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          it("THEN the first note should not have any recorded pairs") {
            val pairsForNote1 = kernel.getPairsForNoteForCurrentUser(note1.id)
            pairsForNote1.shouldBeEmpty()
          }

          it("THEN the second note should have 1 pair recorded") {
            val pairsForNote2 = kernel.getPairsForNoteForCurrentUser(note2.id)
            pairsForNote2.shouldNotBeEmpty()
            pairsForNote2.shouldHaveSize(1)
            pairsForNote2.first().focusTimestampMillis shouldBe note2FocusTime
            pairsForNote2.first().unfocusTimestampMillis shouldBe note2UnfocusTime
          }
        }

        it("WHEN user rapidly switches between 10 notes (Tab Surfer) THEN only notes paused >= 250ms are recorded") {
          val note1 = kernel.testNoteFactory.createTestNote("rapid-switch-1").note
          val note2 = kernel.testNoteFactory.createTestNote("rapid-switch-2").note
          val note3 = kernel.testNoteFactory.createTestNote("rapid-switch-3").note
          val note4 = kernel.testNoteFactory.createTestNote("rapid-switch-4").note
          val note5 = kernel.testNoteFactory.createTestNote("rapid-switch-5").note
          val note6 = kernel.testNoteFactory.createTestNote("rapid-switch-6").note
          val note7 = kernel.testNoteFactory.createTestNote("rapid-switch-7").note
          val note8 = kernel.testNoteFactory.createTestNote("rapid-switch-8").note
          val note9 = kernel.testNoteFactory.createTestNote("rapid-switch-9").note
          val note10 = kernel.testNoteFactory.createTestNote("rapid-switch-10").note

          kernel.awaitZeroOutstandingEventsWithoutDelay()
          val recordedMillisProvider = RecordingCurrentMillisProvider()

          // Simulate rapid note switching with varying pause durations
          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(
              note1.filePath,
              action = FOCUS,
              timestampMillisSinceEpoch = recordedMillisProvider.getCurrentMillisAndRecord(),
            ),
          )
          delay(50) // Too short - note1 won't be recorded
          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(
              note2.filePath,
              action = FOCUS,
              timestampMillisSinceEpoch = recordedMillisProvider.getCurrentMillisAndRecord(),
            ),
          )
          delay(50) // Too short - note2 won't be recorded
          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(
              note3.filePath,
              action = FOCUS,
              timestampMillisSinceEpoch = recordedMillisProvider.getCurrentMillisAndRecord(),
            ),
          )
          delay(50) // Too short - note3 won't be recorded
          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(
              note4.filePath,
              action = FOCUS,
              timestampMillisSinceEpoch = recordedMillisProvider.getCurrentMillisAndRecord(),
            ),
          )
          delay(50) // Too short - note4 won't be recorded
          val note5FocusTime = recordedMillisProvider.getCurrentMillisAndRecord()
          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(note5.filePath, action = FOCUS, timestampMillisSinceEpoch = note5FocusTime),
          )
          delay(350) // 300ms + 50ms buffer - allows note5 pre-write to complete
          val note6FocusTime = recordedMillisProvider.getCurrentMillisAndRecord()
          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(note6.filePath, action = FOCUS, timestampMillisSinceEpoch = note6FocusTime),
          )
          delay(50) // Too short - note6 won't be recorded (even though timestamp gap is 100ms)
          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(
              note7.filePath,
              action = FOCUS,
              timestampMillisSinceEpoch = recordedMillisProvider.getCurrentMillisAndRecord(),
            ),
          )
          delay(50) // Too short - note7 won't be recorded
          val note8FocusTime = recordedMillisProvider.getCurrentMillisAndRecord()
          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(note8.filePath, action = FOCUS, timestampMillisSinceEpoch = note8FocusTime),
          )
          delay(350) // 300ms + 50ms buffer - allows note8 pre-write to complete
          val note9FocusTime = recordedMillisProvider.getCurrentMillisAndRecord()
          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(note9.filePath, action = FOCUS, timestampMillisSinceEpoch = note9FocusTime),
          )
          delay(50) // Too short - note9 won't be recorded
          val note10FocusTime = recordedMillisProvider.getCurrentMillisAndRecord()
          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(note10.filePath, action = FOCUS, timestampMillisSinceEpoch = note10FocusTime),
          )
          delay(500) // 400ms + 100ms buffer - allows note10 pre-write to complete
          val note10UnfocusTime = recordedMillisProvider.getCurrentMillisAndRecord()
          kernel.visitHistoryService.enqueueUnresolvedEvent(
            UnresolvedPendingVisitEvent(
              note10.filePath,
              action = VisitAction.UNFOCUS,
              timestampMillisSinceEpoch = note10UnfocusTime,
            ),
          )
          kernel.visitHistoryService.awaitUnfocusWriteCompletion()
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          // Verify notes with pause < 250ms have no pairs
          kernel.getPairsForNoteForCurrentUser(note1.id).shouldBeEmpty()
          kernel.getPairsForNoteForCurrentUser(note2.id).shouldBeEmpty()
          kernel.getPairsForNoteForCurrentUser(note3.id).shouldBeEmpty()
          kernel.getPairsForNoteForCurrentUser(note4.id).shouldBeEmpty()
          kernel.getPairsForNoteForCurrentUser(note6.id).shouldBeEmpty()
          kernel.getPairsForNoteForCurrentUser(note7.id).shouldBeEmpty()
          kernel.getPairsForNoteForCurrentUser(note9.id).shouldBeEmpty()

          // Verify note5 (paused 300ms) has 1 pair
          val pairs5 = kernel.getPairsForNoteForCurrentUser(note5.id)
          pairs5.shouldNotBeEmpty()
          pairs5.shouldHaveSize(1)
          pairs5.first().focusTimestampMillis shouldBe note5FocusTime
          pairs5.first().unfocusTimestampMillis shouldBe note6FocusTime

          // Verify note8 (paused 300ms) has 1 pair
          val pairs8 = kernel.getPairsForNoteForCurrentUser(note8.id)
          pairs8.shouldNotBeEmpty()
          pairs8.shouldHaveSize(1)
          pairs8.first().focusTimestampMillis shouldBe note8FocusTime
          pairs8.first().unfocusTimestampMillis shouldBe note9FocusTime

          // Verify note10 (paused 400ms) has 1 pair
          val pairs10 = kernel.getPairsForNoteForCurrentUser(note10.id)
          pairs10.shouldNotBeEmpty()
          pairs10.shouldHaveSize(1)
          pairs10.first().focusTimestampMillis shouldBe note10FocusTime
          pairs10.first().unfocusTimestampMillis shouldBe note10UnfocusTime

          // Verify no duplicate pairs
          listOf(note1, note2, note3, note4, note5, note6, note7, note8, note9, note10).forEach { note ->
            val pairs = kernel.getPairsForNoteForCurrentUser(note.id)
            val uniquePairs = pairs.distinctBy { it.focusTimestampMillis to it.unfocusTimestampMillis }
            uniquePairs.size shouldBe pairs.size
          }
        }
      }
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTest(
        thorgTestContext =
          ThorgTestContext(
            // Turn off file watcher for these tests, so that we can have finer control
            // of how events are being processed and makes it easier to expose race conditions,
            // where there is no note.
            fileWatcherFactory = FakeFileWatcherFactory(),
            configOverrides =
              ConfigOverrides(
                visitationHistoryConfig =
                  VisitationHistoryConfigImpl(
                    minVisitationMillis = minVisitationThresholdMillis,
                    autoUnfocusTtlMillis = 180_000L,
                    inCloseVicinityMillis = -10_000,
                  ),
              ),
          ),
      ),
  )
