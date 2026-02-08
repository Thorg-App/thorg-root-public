package com.thorg.core.index.searchIndex

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.request.DateFilter
import com.thorg.core.data.request.PredefinedTimeFilter
import io.kotest.matchers.shouldBe

class NoteNameLookupRequestTest : AsgardDescribeSpec({

  describe("NoteNameLookupRequest") {

    describe("GIVEN a request with a non-blank lookup string") {

      it("THEN isEmptyOfQueryStrings() returns false") {
        val request = NoteNameLookupRequest(
          lookupString = "kotlin",
        )

        request.isEmptyOfQueryStrings() shouldBe false
      }
    }

    describe("GIVEN a request with an empty lookup string") {

      it("THEN isEmptyOfQueryStrings() returns true") {
        val request = NoteNameLookupRequest(
          lookupString = "",
        )

        request.isEmptyOfQueryStrings() shouldBe true
      }
    }

    describe("GIVEN a request with a blank (whitespace only) lookup string") {

      it("THEN isEmptyOfQueryStrings() returns true") {
        val request = NoteNameLookupRequest(
          lookupString = "   ",
        )

        request.isEmptyOfQueryStrings() shouldBe true
      }
    }

    describe("GIVEN any NoteNameLookupRequest") {

      it("THEN inSubtreeNameFilter is always null") {
        val requestWithFilters = NoteNameLookupRequest(
          lookupString = "test",
          maxResultCount = 10,
          visitedDateFilter = DateFilter(predefined = PredefinedTimeFilter.SINCE_TODAY),
          updateDateFilter = DateFilter(predefined = PredefinedTimeFilter.SINCE_YESTERDAY),
        )

        requestWithFilters.inSubtreeNameFilter shouldBe null
      }
    }

    describe("GIVEN a request with date filters") {

      it("THEN filters are accessible via CommonRetrieveRequest interface") {
        val visitedFilter = DateFilter(predefined = PredefinedTimeFilter.SINCE_1_WEEK_AGO)
        val updateFilter = DateFilter(predefined = PredefinedTimeFilter.SINCE_1_MONTH_AGO)

        val request = NoteNameLookupRequest(
          lookupString = "query",
          visitedDateFilter = visitedFilter,
          updateDateFilter = updateFilter,
        )

        request.visitedDateFilter shouldBe visitedFilter
        request.updateDateFilter shouldBe updateFilter
      }
    }

    describe("GIVEN a request with maxResultCount") {

      it("THEN maxResultCount is accessible") {
        val request = NoteNameLookupRequest(
          lookupString = "test",
          maxResultCount = 25,
        )

        request.maxResultCount shouldBe 25
      }
    }

    describe("GIVEN a request with default values") {

      it("THEN default values are null for optional fields") {
        val request = NoteNameLookupRequest(
          lookupString = "minimal",
        )

        request.maxResultCount shouldBe null
        request.visitedDateFilter shouldBe null
        request.updateDateFilter shouldBe null
        request.inSubtreeNameFilter shouldBe null
      }
    }
  }
})
