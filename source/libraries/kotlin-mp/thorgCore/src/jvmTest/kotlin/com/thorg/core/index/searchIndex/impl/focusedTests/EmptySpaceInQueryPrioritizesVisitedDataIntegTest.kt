@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.thorg.core.index.searchIndex.impl.focusedTests

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.DateFilterRange
import com.asgard.core.util.time.currentMillis
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.core.Note
import com.thorg.core.data.request.DateFilter
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.data.shouldHaveSize
import com.thorg.core.kernel.search
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ConfigOverrides
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import com.thorg.test.integsetup.scheduleFocusUnfocusVisitHistoryUsingCurrentTime
import com.thorg.testsetup.extensions.shouldHaveOnlyTheFollowingNoteNames
import com.thorg.testsetup.extensions.shouldHaveSameIdNameContent
import com.thorg.testsetup.extensions.shouldNotHaveNoteNames
import com.thorg.visitHistory.extensions.defaultForTests
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/** [empty-query-gives-content-by-update-date](thorg://notes/hg4zc34gecow2073kaqxj5x) */
@OptIn(ExperimentalKotest::class)
@AnchorPoint("anchor_point.8IdtxFsXD5uSfkvR9MZlxvFP")
class EmptySpaceInQueryPrioritizesVisitedDataIntegTest :
  ThorgKernelDescribeSpec(
    {
      val out = outFactory.getOutForClass(EmptySpaceInQueryPrioritizesVisitedDataIntegTest::class)

      describe("WHEN using empty query (space) ' '").config(isIntegTestEnabled()) {

        describe("When a couple regular notes have updated visited history") {
          val first = kernel.notes().first()
          val middle = kernel.notes().toList()[kernel.notes().toList().size / 2]
          val last = kernel.notes().last()

          val notesWithSetVisitDate: Set<Note> = setOf(first, middle, last)

          // Record the events in reverse order so that first note will have the
          // newest timestamp.
          kernel.scheduleFocusUnfocusVisitHistoryUsingCurrentTime(last)
          kernel.scheduleFocusUnfocusVisitHistoryUsingCurrentTime(middle)
          kernel.scheduleFocusUnfocusVisitHistoryUsingCurrentTime(first)

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          val maxResultCount = 20
          val results =
            kernel.search(
              SimpleSearchRequestUI(" ", maxResultCount = maxResultCount),
            )

          it("THEN should fill out the requested size") {
            results.shouldHaveSize(maxResultCount)
          }

          describe("visit date testing") {
            it("THEN those notes should come out on top in the order of most recently visited") {
              results.noteBundle.asNotes().take(3).toList().let { firstThree ->
                firstThree[0] shouldHaveSameIdNameContent first
                firstThree[1] shouldHaveSameIdNameContent middle
                firstThree[2] shouldHaveSameIdNameContent last
              }
            }
          }

          describe("unvisited notes testing") {
            val notesThatComeAfterVisitedNotes = results.noteBundle.asNotes().drop(notesWithSetVisitDate.size)

            it("THEN unvisited notes should have expected count") {
              notesThatComeAfterVisitedNotes.size shouldBe (maxResultCount - notesWithSetVisitDate.size)
            }

            it("THEN all unvisited notes should have lastVisitedMillis of 0") {
              notesThatComeAfterVisitedNotes.forEach { note ->
                note.lastVisitedMillis() shouldBe 0L
              }
            }
          }
        }

        describe("empty query works with timestamp cut offs") {
          val noteIncluded = kernel.testNoteFactory.createTestNote("timestamp-cutoff.should-be-in").note
          val noteExcluded = kernel.testNoteFactory.createTestNote("timestamp-cutoff.should-be-out").note

          kernel.scheduleFocusUnfocusVisitHistoryUsingCurrentTime(noteExcluded)
          delay(2)
          val cutoff = currentMillis()
          delay(2)
          kernel.scheduleFocusUnfocusVisitHistoryUsingCurrentTime(noteIncluded)
          kernel.awaitZeroOutstandingEventsWithoutDelay()

          val customRange =
            DateFilterRange(
              fromInclusive = Instant.fromEpochMilliseconds(cutoff),
              toInclusive = null,
            )

          val results =
            kernel.search(
              SimpleSearchRequestUI(
                " ",
                visitedDateFilter =
                  DateFilter(
                    customRange = customRange,
                  ),
              ),
            )

          it("should include note with visit after cut off") {
            results.noteBundle.shouldHaveOnlyTheFollowingNoteNames(noteIncluded.noteNameOriginalCase)
          }

          it("should not include note with visit before cut off") {
            results.noteBundle shouldNotHaveNoteNames (listOf(noteExcluded.noteNameOriginalCase))
          }
        }

        describe("WHEN we search under hierarchy with empty query") {
          // This will be outside the hierarchy
          val noteOutsideOfHierarchyWithVisitEvent = kernel.notes().first()
          kernel.scheduleFocusUnfocusVisitHistoryUsingCurrentTime(noteOutsideOfHierarchyWithVisitEvent)

          // Notes in the hierarchy
          val n1 = kernel.testNoteFactory.createTestNote("empty-query-test-hierarchy.n1").note
          val n2 = kernel.testNoteFactory.createTestNote("empty-query-test-hierarchy.n2").note
          val n3 = kernel.testNoteFactory.createTestNote("empty-query-test-hierarchy.n3").note

          // Add visit events to n2 and n3 with n2 being latest.
          kernel.scheduleFocusUnfocusVisitHistoryUsingCurrentTime(n3)
          kernel.scheduleFocusUnfocusVisitHistoryUsingCurrentTime(n2)

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          val results =
            kernel.search(
              SimpleSearchRequestUI(
                " ",
                maxResultCount = 20,
                inSubtreeNameFilter = "empty-query-test-hierarchy",
              ),
            )

          it("should have 3 results") {
            results.shouldHaveSize(3)
          }

          it("n2 being visited last should come at top") {
            results.noteBundle.asNotes()[0] shouldHaveSameIdNameContent n2
          }

          it("n3 being visited before n2 should come second") {
            results.noteBundle.asNotes()[1] shouldHaveSameIdNameContent n3
          }

          it("n1 not having visit event should come last") {
            results.noteBundle.asNotes()[2] shouldHaveSameIdNameContent n1
          }
        }
      }
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTestPrepopulated(
        1000,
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
