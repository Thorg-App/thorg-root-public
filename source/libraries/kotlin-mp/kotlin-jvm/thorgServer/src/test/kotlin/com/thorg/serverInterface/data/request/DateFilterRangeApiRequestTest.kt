package com.thorg.serverInterface.data.request

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import java.time.Instant

class DateFilterRangeApiRequestTest :
  DescribeSpec({

    describe("DateFilterRangeApiRequest") {

      describe("toJson()") {

        it("SHOULD serialize request with null dates") {
          val request =
            DateFilterRangeApiRequest(
              fromInclusive = null,
              toInclusive = null,
            )

          val json = request.toJson()

          json shouldBe "{}"
        }

        it("SHOULD serialize request with fromInclusive date") {
          val request =
            DateFilterRangeApiRequest(
              fromInclusive = Instant.parse("2024-01-01T00:00:00Z"),
              toInclusive = null,
            )

          val json = request.toJson()

          json shouldContain "fromInclusive"
          json shouldContain "2024-01-01T00:00:00Z"
        }

        it("SHOULD serialize request with toInclusive date") {
          val request =
            DateFilterRangeApiRequest(
              fromInclusive = null,
              toInclusive = Instant.parse("2024-12-31T23:59:59Z"),
            )

          val json = request.toJson()

          json shouldContain "toInclusive"
          json shouldContain "2024-12-31T23:59:59Z"
        }

        it("SHOULD serialize request with both dates") {
          val request =
            DateFilterRangeApiRequest(
              fromInclusive = Instant.parse("2024-01-01T00:00:00Z"),
              toInclusive = Instant.parse("2024-12-31T23:59:59Z"),
            )

          val json = request.toJson()

          json shouldContain "fromInclusive"
          json shouldContain "2024-01-01T00:00:00Z"
          json shouldContain "toInclusive"
          json shouldContain "2024-12-31T23:59:59Z"
        }
      }
    }
  })
