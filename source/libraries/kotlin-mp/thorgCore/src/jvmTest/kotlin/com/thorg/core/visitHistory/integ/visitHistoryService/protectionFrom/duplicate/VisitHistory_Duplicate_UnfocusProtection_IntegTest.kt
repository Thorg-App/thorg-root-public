package com.thorg.core.visitHistory.integ.visitHistoryService.protectionFrom.duplicate

import com.asgard.core.annotation.AnchorPoint
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.core.visitHistory.integ.testsetup.EventEnqueuerHelper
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

/** TC for [Protect from Duplicate UNFOCUS](thorg://notes/7p65g7g4rezedetrhy1e7lt) */
@AnchorPoint("anchor_point.EJCFQWr0zl2MXIOxLqGEOabl.E")
@OptIn(ExperimentalKotest::class)
class VisitHistory_Duplicate_UnfocusProtection_IntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(VisitHistory_Duplicate_UnfocusProtection_IntegTest::class)

      describe(VisitHistory_Duplicate_UnfocusProtection_IntegTest::class.simpleName!!).config(isIntegTestEnabled()) {

        /** [Protect API from Double Unfocus](thorg://notes/lgge06kfwejqiul03ch3gj4) */
        describe("Duplicate unfocus protection") {
          describe("GIVEN a note with FOCUS followed by UNFOCUS") {
            val note = kernel.testNoteFactory.createTestNote("duplicate-unfocus-test").note
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            val recordedMillisProvider = RecordingCurrentMillisProvider()
            val eventEnqueuerHelper =
              EventEnqueuerHelper(
                kernel,
                recordedMillisProvider,
              )

            val focusTime = eventEnqueuerHelper.enqueue_FOCUS(note)
            val unfocusTime = eventEnqueuerHelper.enqueue_UNFOCUS_withAwait(note)

            describe("WHEN we try to record another UNFOCUS event") {
              eventEnqueuerHelper.enqueue_UNFOCUS_noAwait(note)
              eventEnqueuerHelper.enqueue_UNFOCUS_noAwait(note)

              kernel.visitHistoryService.awaitUnfocusWriteCompletion()
              delay(1)

              it("THEN the duplicate UNFOCUS should be ignored, keeping only 1 pair") {
                kernel.awaitZeroOutstandingEventsWithoutDelay()

                val bundle = kernel.visitHistoryService.getAllVisitEventsForUser(kernel.workspace().getVaults())
                val pairsForNote = bundle.pairsForNote[note.id] ?: emptyList()

                // One FOCUS+UNFOCUS becomes one pair
                pairsForNote.shouldHaveSize(1)
                pairsForNote[0].focusTimestampMillis shouldBe focusTime
                pairsForNote[0].unfocusTimestampMillis shouldBe unfocusTime
              }
            }
          }

          describe("GIVEN a note with only UNFOCUS (no prior FOCUS)") {
            val note = kernel.testNoteFactory.createTestNote("unfocus-only-test").note
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            val recordedMillisProvider = RecordingCurrentMillisProvider()
            val eventEnqueuerHelper =
              EventEnqueuerHelper(
                kernel,
                recordedMillisProvider,
              )

            eventEnqueuerHelper.enqueue_UNFOCUS_noAwait(note)

            describe("WHEN we try to record another UNFOCUS event") {
              eventEnqueuerHelper.enqueue_UNFOCUS_noAwait(note)

              kernel.visitHistoryService.awaitUnfocusWriteCompletion()

              it("Still 0 pairs as unfocus are ignored without focus.") {
                kernel.awaitZeroOutstandingEventsWithoutDelay()

                val bundle = kernel.visitHistoryService.getAllVisitEventsForUser(kernel.workspace().getVaults())
                val pairsForNote = bundle.pairsForNote[note.id] ?: emptyList()

                pairsForNote.shouldHaveSize(0)
              }
            }
          }

          describe("GIVEN a note with FOCUS event") {
            val note = kernel.testNoteFactory.createTestNote("valid-unfocus-test").note
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            val recordedMillisProvider = RecordingCurrentMillisProvider()
            val eventEnqueuerHelper =
              EventEnqueuerHelper(
                kernel,
                recordedMillisProvider,
              )

            val focusTime = eventEnqueuerHelper.enqueue_FOCUS(note)

            describe("WHEN we record a valid UNFOCUS event") {
              val unfocusTime = eventEnqueuerHelper.enqueue_UNFOCUS_withAwait(note)

              it("THEN the UNFOCUS should be recorded (not ignored) as 1 pair") {
                kernel.awaitZeroOutstandingEventsWithoutDelay()
                val bundle = kernel.visitHistoryService.getAllVisitEventsForUser(kernel.workspace().getVaults())
                val pairsForNote = bundle.pairsForNote[note.id] ?: emptyList()

                // One FOCUS+UNFOCUS becomes one pair
                pairsForNote.shouldHaveSize(1)
                pairsForNote[0].focusTimestampMillis shouldBe focusTime
                pairsForNote[0].unfocusTimestampMillis shouldBe unfocusTime
              }
            }
          }

          describe("GIVEN a note with no visit history") {
            val note = kernel.testNoteFactory.createTestNote("empty-history-test").note
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            val recordedMillisProvider = RecordingCurrentMillisProvider()

            val eventEnqueuerHelper =
              EventEnqueuerHelper(
                kernel,
                recordedMillisProvider,
              )
            describe("WHEN we record an UNFOCUS event on empty history") {
              eventEnqueuerHelper.enqueue_UNFOCUS_withAwait(note)

              it("THEN the UNFOCUS should NOT be recorded (did not have matching focus)") {
                val bundle = kernel.visitHistoryService.getAllVisitEventsForUser(kernel.workspace().getVaults())
                val pairsForNote = bundle.pairsForNote[note.id] ?: emptyList()

                pairsForNote.shouldHaveSize(0)
              }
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
