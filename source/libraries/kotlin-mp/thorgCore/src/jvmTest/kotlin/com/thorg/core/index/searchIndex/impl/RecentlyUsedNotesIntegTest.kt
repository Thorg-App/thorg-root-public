package com.thorg.core.index.searchIndex.impl

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.Constants
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.kernel.ThorgKernel
import com.thorg.core.testing.TestDataCommit
import com.thorg.test.integsetup.ThorgKernelTestSetup
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe

private lateinit var thorgKernel: ThorgKernel

@OptIn(ExperimentalKotest::class)
class RecentlyUsedNotesIntegTest :
  AsgardDescribeSpec({

    afterSpec {
      if (::thorgKernel.isInitialized) {
        thorgKernel.close()
      }
    }

    describe("recentlyUsedNotes").config(enabledIf = { isIntegTestEnabled() }) {

      thorgKernel =
        ThorgKernelTestSetup.startKernelWaitFor(
          TestDataCommit.THORG_VAULT_PRIVATE_WITHOUT_ASSETS_MODIFIED_FOR_TESTS_1,
          listOf(
            WorkspaceStateMarker.SearchIsReady,
          ),
          "RecentlyUsedNotesIntegTest",
          thorgTestContext = ThorgTestContext.empty(),
        )

      it("should return notes sorted by visited date descending") {
        // GIVEN
        val searchIndex = thorgKernel.workspace().getSearchIndex()

        // WHEN
        val recentNotes = searchIndex.recentlyUsedNotes(5)

        // THEN
        recentNotes shouldHaveSize 5

        // Verify they are sorted by visited date (most recent first)
        val visitedDates = recentNotes.map { it.lastVisitedMillis() }
        visitedDates shouldBe visitedDates.sortedDescending()
      }

      it("should limit results to specified count") {
        // GIVEN
        val searchIndex = thorgKernel.workspace().getSearchIndex()
        val requestedCount = 10

        // WHEN
        val recentNotes = searchIndex.recentlyUsedNotes(requestedCount)

        // THEN
        recentNotes shouldHaveSize requestedCount
      }

      it("should use default limit constant") {
        // GIVEN
        val searchIndex = thorgKernel.workspace().getSearchIndex()

        // WHEN
        val recentNotes = searchIndex.recentlyUsedNotes(Constants.Search.RECENTLY_USED_NOTES_QUERY_LIMIT)

        // THEN
        // Should not throw and should return results
        recentNotes shouldHaveSize Constants.Search.RECENTLY_USED_NOTES_QUERY_LIMIT
      }
    }
  })
