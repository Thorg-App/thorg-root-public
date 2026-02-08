@file:OptIn(ExperimentalTime::class)

package com.thorg.core.visitHistory.integ.searchRelated

import com.asgard.core.data.DateFilterRange
import com.asgard.testTools.extensionMethods.toEpochMillisInstant
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.core.Note
import com.thorg.core.data.request.DateFilter
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.data.response.SearchReply
import com.thorg.core.data.shouldHaveSize
import com.thorg.core.kernel.search
import com.thorg.core.visitHistory.data.VisitAction.*
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.core.visitHistory.integ.testsetup.EventEnqueuerHelper
import com.thorg.core.visitHistory.integ.testsetup.RecordingCurrentMillisProvider
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ConfigOverrides
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.visitHistory.extensions.defaultForTests
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.ExperimentalTime

private const val MARKDOWN_CONTENT = "same content for both notes"

/**
 * Test that we are able to filter by visit dates WHEN notes were visited. */
@OptIn(ExperimentalKotest::class)
class VisitHistorySearchFilterAfterNoteVisitIntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(VisitHistorySearchFilterAfterNoteVisitIntegTest::class)

      describe("GIVEN 2 existing notes with the SAME markdown content").config(isIntegTestEnabled()) {
        val note1 = createNoteWithContent("note-1")
        val note2 = createNoteWithContent("note-2")
        kernel.awaitZeroOutstandingEventsWithoutDelay()

        val recordedMillisProvider = RecordingCurrentMillisProvider()
        val eventEnqueuerHelper = EventEnqueuerHelper(kernel, recordedMillisProvider)

        describe("WHEN we visited note-1 and after visited note-2") {
          eventEnqueuerHelper.enqueueVisitEvent(note1, FOCUS)
          delay(1)
          val note1UnfocusTime = eventEnqueuerHelper.enqueueVisitEvent(note1, UNFOCUS)

          delay(5)

          eventEnqueuerHelper.enqueueVisitEvent(note2, FOCUS)
          delay(1)
          val note2UnfocusTime = eventEnqueuerHelper.enqueueVisitEvent(note2, UNFOCUS)

          kernel.visitHistoryService.awaitUnfocusWriteCompletion(5.seconds)
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          describe("THEN: Sanity check able to search both notes") {
            val reply = kernel.search(SimpleSearchRequestUI(MARKDOWN_CONTENT))

            reply.shouldHaveSize(2)
          }

          describe("WHEN we filter by visit date") {
            it("WHEN search with filtering criteria matching note 1 THEN only match note-1") {
              val reply =
                searchForContentInVisitedRange(
                  DateFilterRange(
                    fromInclusive = (note1UnfocusTime - 1).toEpochMillisInstant(),
                    toInclusive = (note1UnfocusTime + 1).toEpochMillisInstant(),
                  ),
                )
              reply.shouldHaveSize(1)

              reply.noteBundle
                .asNotes()
                .first()
                .noteNameOriginalCase shouldBe "note-1"
            }

            it("WHEN search with filtering criteria matching note 2 THEN only match note-2") {
              val reply =
                searchForContentInVisitedRange(
                  DateFilterRange(
                    fromInclusive = (note2UnfocusTime - 1).toEpochMillisInstant(),
                    toInclusive = (note2UnfocusTime + 1).toEpochMillisInstant(),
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
        thorgTestContext =
          ThorgTestContext(
            configOverrides =
              ConfigOverrides(
                visitationHistoryConfig =
                  VisitationHistoryConfigImpl.defaultForTests().withMinVisitHistoryThreshold(Duration.ZERO),
              ),
          ),
      ),
  )

private suspend fun ThorgKernelDescribeSpec.createNoteWithContent(noteName: String): Note =
  kernel.testNoteFactory.createTestNote(noteName, markdownRawContent = MARKDOWN_CONTENT).note

private suspend fun ThorgKernelDescribeSpec.searchForContentInVisitedRange(customRange: DateFilterRange): SearchReply =
  kernel.search(
    SimpleSearchRequestUI(
      MARKDOWN_CONTENT,
      visitedDateFilter =
        DateFilter(
          customRange =
          customRange,
        ),
    ),
  )
