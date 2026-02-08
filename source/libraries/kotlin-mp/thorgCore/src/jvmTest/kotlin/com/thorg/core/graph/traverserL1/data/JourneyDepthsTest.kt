package com.thorg.core.graph.traverserL1.data

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class JourneyDepthsTest :
  DescribeSpec({

    describe("ZeroedOutBuilder") {
      it("Should set zero for unset field") {
        val buildFromZeroedOut = JourneyDepths.Companion.buildFromZeroedOut {}

        buildFromZeroedOut.embed shouldBe 0
      }

      it("should set value for set field") {
        val buildFromZeroedOut =
          JourneyDepths.Companion.buildFromZeroedOut {
            embed = 5
          }

        buildFromZeroedOut.embed shouldBe 5
      }
    }
  })
