package com.asgard.core.file

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe

@OptIn(ExperimentalKotest::class)
class DirectoryCompanionIntegTest :
  AsgardDescribeSpec({

    describe("DirectoryCompanionIntegTest").config(isIntegTestEnabled()) {
      it("home()") {
        // I think current implementation will fail on windows so adding this catch issue test.
        Directory.home() shouldBe directory(System.getProperty("user.home"))
      }

      it("workingDir()") {
        Directory.workingDir() shouldBe directory(System.getProperty("user.dir"))
      }
    }
  })
