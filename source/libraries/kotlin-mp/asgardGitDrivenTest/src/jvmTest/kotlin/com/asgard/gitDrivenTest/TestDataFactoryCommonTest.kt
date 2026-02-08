package com.asgard.gitDrivenTest

import com.asgard.testTools.isIntegTestEnabled
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.string.shouldContain

class TestDataFactoryCommonTest :
  DescribeSpec({

    describe("GIVEN test data factory").config(enabledIf = { isIntegTestEnabled() }) {
      val testDataFactoryJVM =
        TestDataFactoryCommon(
          UnitTestFactory.localRepoFactory(),
          UnitTestFactory.testPathMaker(),
          UnitTestFactory.outFactory(),
        )

      it("Be able to get a file from it") {
        val repo = testDataFactoryJVM.getSubmoduleTestDataAsNewTmpDir("TestDataFactoryCommonTest")

        repo.hardResetToCommit("2921769")
        val file = repo.asDirectory().resolve("file-with-number.txt")

        file.verifyExists()

        file.readText() shouldContain "2"
      }
    }
  })
