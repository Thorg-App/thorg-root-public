package com.asgard.gitDrivenTest

import com.asgard.core.testTools.TestRanMarkerAdder
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import com.asgard.testTools.isLoadTestEnabled
import io.kotest.common.ExperimentalKotest

@OptIn(ExperimentalKotest::class)
class AddTestRanMarker :
  AsgardDescribeSpec({
    val adder = TestRanMarkerAdder("asgardGitDrivenTest")

    describe("AddTestRanMarker-integ-marker").config(isIntegTestEnabled()) {
      it("integ-marker") {
        adder.markJVMIntegRan()
      }
    }

    describe("AddTestRanMarker-load-marker").config(isLoadTestEnabled()) {
      it("load-marker") {
        adder.markJVMLoadRan()
      }
    }

    describe("AddTestRanMarker-unit-test-marker") {
      it("unit-test-marker") {
        adder.markJVMUnitRan()
      }
    }
  })
