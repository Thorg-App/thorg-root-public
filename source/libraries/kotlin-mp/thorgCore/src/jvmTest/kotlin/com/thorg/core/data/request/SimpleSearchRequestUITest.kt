package com.thorg.core.data.request

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.reflection.getFieldsOfType
import io.kotest.matchers.shouldBe

class SimpleSearchRequestUITest :
  AsgardDescribeSpec({

    describe("isTimeFiltered") {
      it("_allDateFilters should include all date filters to correctly power isTimeFiltered") {
        val request = SimpleSearchRequestUI()

        // Here we will use reflection to get all fields of type DateFilter and compare
        // their count with _allDateFilters size.
        request.getFieldsOfType<DateFilter>().size shouldBe request._allDateFilters.size
      }

      describe("should return true if any date filter is set") {
        it("updateDateFilter") {
          val requestWithUpdateDateFilter =
            SimpleSearchRequestUI(
              updateDateFilter = DateFilter.SINCE_YESTERDAY,
            )
          requestWithUpdateDateFilter.isTimeFiltered() shouldBe true
        }

        it("visitedDateFilter") {
          val requestWithVisitedDateFilter =
            SimpleSearchRequestUI(
              visitedDateFilter = DateFilter.SINCE_YESTERDAY,
            )
          requestWithVisitedDateFilter.isTimeFiltered() shouldBe true
        }
      }
    }
  })
