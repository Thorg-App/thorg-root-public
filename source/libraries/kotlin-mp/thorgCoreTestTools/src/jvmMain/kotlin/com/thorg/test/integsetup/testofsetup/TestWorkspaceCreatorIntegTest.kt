package com.thorg.test.integsetup.testofsetup

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.matchers.shouldNotBe

class TestWorkspaceCreatorIntegTest :
  AsgardDescribeSpec({

    describe("createNewWorkspaceDirectoryWith1Vault").config(isIntegTestEnabled()) {
      it("Should create a new directory workspace on each call") {

        val partOfWorkspaceDirName = "TestWorkspaceCreatorIntegTest"
        val ws1 =
          com.thorg.test.integsetup.TestWorkspaceCreator.instance().createNewWorkspaceWith1Vault(
            partOfWorkspaceDirName,
          )

        val ws2 =
          com.thorg.test.integsetup.TestWorkspaceCreator.instance().createNewWorkspaceWith1Vault(
            partOfWorkspaceDirName,
          )

        ws1.path shouldNotBe ws2.path
      }
    }
  })
