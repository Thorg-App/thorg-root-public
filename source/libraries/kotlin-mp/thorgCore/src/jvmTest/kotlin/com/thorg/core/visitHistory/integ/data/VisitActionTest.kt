package com.thorg.core.visitHistory.integ.data

import com.asgard.testTools.benchmarker.BenchMarkerJVM
import com.thorg.core.visitHistory.data.VisitAction
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

suspend fun main(args: Array<String>) {
  BenchMarkerJVM
    .benchMark(iterations = 1000000) {
      VisitAction.fromShortName("U")
    }.printFormattedTable()
}

class VisitActionTest :
  DescribeSpec({

    describe("shortName property") {
      it("FOCUS should have shortName 'F'") {
        VisitAction.FOCUS.shortName shouldBe "F"
      }

      it("UNFOCUS should have shortName 'U'") {
        VisitAction.UNFOCUS.shortName shouldBe "U"
      }
    }

    describe("fromShortName companion function") {
      it("should work with all shortnames") {
        VisitAction.entries.forEach {
          VisitAction.fromShortName(it.shortName) shouldBe it
        }
      }

      it("should return FOCUS for shortName 'F'") {
        VisitAction.fromShortName("F") shouldBe VisitAction.FOCUS
      }

      it("should return UNFOCUS for shortName 'U'") {
        VisitAction.fromShortName("U") shouldBe VisitAction.UNFOCUS
      }

      it("should throw IllegalArgumentException for unknown shortName") {
        shouldThrow<IllegalArgumentException> {
          VisitAction.fromShortName("X")
        }.message shouldBe "Unknown VisitAction shortName: X"
      }

      it("should throw IllegalArgumentException for empty shortName") {
        shouldThrow<IllegalArgumentException> {
          VisitAction.fromShortName("")
        }.message shouldBe "Unknown VisitAction shortName: "
      }

      it("should throw IllegalArgumentException for lowercase shortName") {
        shouldThrow<IllegalArgumentException> {
          VisitAction.fromShortName("f")
        }.message shouldBe "Unknown VisitAction shortName: f"
      }
    }
  })
