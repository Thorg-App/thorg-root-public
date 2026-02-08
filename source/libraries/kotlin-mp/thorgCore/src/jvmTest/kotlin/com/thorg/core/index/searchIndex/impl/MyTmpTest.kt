package com.thorg.core.index.searchIndex.impl

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.common.ExperimentalKotest

@OptIn(ExperimentalKotest::class)
class MyTmpTest :
  AsgardDescribeSpec({
    afterSpec {
      println("MyTmpTest: afterSpec")
    }

    describe("MyTmpTest").config(isIntegTestEnabled()) {
      it("MyTmpTest") {
      }
    }
  })
