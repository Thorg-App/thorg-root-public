@file:OptIn(ExperimentalTime::class)

package com.thorg.core.visitHistory.integ.searchRelated

import com.asgard.core.data.DateFilterRange
import com.asgard.core.lifecycle.use
import com.asgard.testTools.extensionMethods.toEpochMillisInstant
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.request.DateFilter
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.data.shouldHaveSize
import com.thorg.core.kernel.search
import com.thorg.core.visitHistory.data.UnresolvedPendingVisitEvent
import com.thorg.core.visitHistory.data.VisitAction
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.core.visitHistory.integ.testsetup.RecordingCurrentMillisProvider
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ConfigOverrides
import com.thorg.test.integsetup.kernelForTest.ThorgKernelForTestsFactory
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.visitHistory.extensions.defaultForTests
import io.kotest.common.ExperimentalKotest
import io.kotest.common.runBlocking
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.ExperimentalTime

private const val CONTENT = "same content for both notes"
private var note1UnfocusTime: Long = 0
private var note2UnfocusTime: Long = 0

/**
 * Test that we are able to filter by visit dates when kernel was
 * just initialized without modifications. */
@OptIn(ExperimentalKotest::class)
class VisitHistorySearchFilterRightAfterInitIntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(VisitHistorySearchFilterRightAfterInitIntegTest::class)

      describe(VisitHistorySearchFilterRightAfterInitIntegTest::class.simpleName!!).config(isIntegTestEnabled()) {

        describe("WHEN we just initialized without modification to the files") {
          describe("Sanity check able to search both notes") {
            val reply = kernel.search(SimpleSearchRequestUI(CONTENT))

            reply.shouldHaveSize(2)
          }

          describe("Sanity check visit history records exist in general") {
            val visitPairsBundle = kernel.visitHistoryService.getAllVisitEventsForUser(kernel.vaults())

            val allFlat = visitPairsBundle.allFlat()
            // 2 notes, each with 1 FOCUS+UNFOCUS pair = 2 pairs total
            allFlat.size shouldBe 2

            out.info(
              "Total visit pairs recorded: ${allFlat.size}, PAIRS: [${
                allFlat.joinToString(", ")
              }]",
            )
          }

          describe("WHEN we filter by visit date") {
            it("search with filtering criteria matching note 1") {
              val reply =
                kernel.search(
                  SimpleSearchRequestUI(
                    CONTENT,
                    visitedDateFilter =
                      DateFilter(
                        customRange =
                          DateFilterRange(
                            fromInclusive = (note1UnfocusTime - 1).toEpochMillisInstant(),
                            toInclusive = (note1UnfocusTime + 1).toEpochMillisInstant(),
                          ),
                      ),
                  ),
                )
              reply.shouldHaveSize(1)

              reply.noteBundle
                .asNotes()
                .first()
                .noteNameOriginalCase shouldBe "note-1"
            }

            it("search with filtering criteria matching note 2") {
              val reply =
                kernel.search(
                  SimpleSearchRequestUI(
                    CONTENT,
                    visitedDateFilter =
                      DateFilter(
                        customRange =
                          DateFilterRange(
                            fromInclusive = (note2UnfocusTime - 1).toEpochMillisInstant(),
                            toInclusive = (note2UnfocusTime + 1).toEpochMillisInstant(),
                          ),
                      ),
                  ),
                )
              reply.shouldHaveSize(1)

              reply.noteBundle
                .asNotes()
                .first()
                .noteNameOriginalCase shouldBe "note-2"
            }
          }
        }
      }
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTest(
        thorgTestContext = preInit(),
      ),
  )

private fun preInit(): ThorgTestContext =
  runBlocking {
    ThorgKernelForTestsFactory
      .standard()
      .default()
      .invoke(
        ThorgTestContext(
          configOverrides =
            ConfigOverrides(
              VisitationHistoryConfigImpl.defaultForTests().withMinVisitHistoryThreshold(
                1.milliseconds,
              ),
            ),
        ),
      ).use { kernel ->
        val recordedMillisProvider = RecordingCurrentMillisProvider()

        val note1 =
          kernel.testNoteFactory
            .createTestNote(
              "note-1",
              markdownRawContent = CONTENT,
            ).note

        kernel.visitHistoryService.enqueueUnresolvedEvent(
          UnresolvedPendingVisitEvent(
            path = note1.filePath,
            action = VisitAction.FOCUS,
            timestampMillisSinceEpoch = recordedMillisProvider.getCurrentMillisAndRecord(),
          ),
        )
        delay(10)
        note1UnfocusTime = recordedMillisProvider.getCurrentMillisAndRecord()
        kernel.visitHistoryService.enqueueUnresolvedEvent(
          UnresolvedPendingVisitEvent(
            path = note1.filePath,
            action = VisitAction.UNFOCUS,
            timestampMillisSinceEpoch = note1UnfocusTime,
          ),
        )
        kernel.visitHistoryService.awaitUnfocusWriteCompletion()
        delay(1)

        val note2 =
          kernel.testNoteFactory
            .createTestNote(
              "note-2",
              markdownRawContent = CONTENT,
            ).note

        kernel.visitHistoryService.enqueueUnresolvedEvent(
          UnresolvedPendingVisitEvent(
            path = note2.filePath,
            action = VisitAction.FOCUS,
            timestampMillisSinceEpoch = recordedMillisProvider.getCurrentMillisAndRecord(),
          ),
        )
        delay(10)
        note2UnfocusTime = recordedMillisProvider.getCurrentMillisAndRecord()
        kernel.visitHistoryService.enqueueUnresolvedEvent(
          UnresolvedPendingVisitEvent(
            path = note2.filePath,
            action = VisitAction.UNFOCUS,
            timestampMillisSinceEpoch = note2UnfocusTime,
          ),
        )
        kernel.visitHistoryService.awaitUnfocusWriteCompletion()

        delay(1)

        kernel.awaitZeroOutstandingEventsWithoutDelay()

        ThorgTestContext(
          directoryWorkspace = kernel.workspace().directoryWorkspace,
        )
      }
  }
