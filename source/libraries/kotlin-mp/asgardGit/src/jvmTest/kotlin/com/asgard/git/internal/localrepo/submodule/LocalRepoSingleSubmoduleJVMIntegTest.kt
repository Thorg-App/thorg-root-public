package com.asgard.git.internal.localrepo.submodule

import com.asgard.git.internal.localrepo.localRepoTestFactory
import com.asgard.testTools.isIntegTestEnabled
import com.asgard.testTools.testPathMaker
import io.kotest.core.spec.style.DescribeSpec
import com.asgard.testTools.extensionMethods.normalizeLineEndings
import io.kotest.matchers.shouldBe

private object SingleSubmoduleTestConstants {
  object Repos {
    val top1 =
      SubmoduleTestRepo(
        "git@github.com:thorg-dev-test-access/test-data-submodules-top1.git",
      )

    val singleSubmodule =
      SubmoduleTestRepo(
        "git@github.com:thorg-dev-test-access/test-data-submodules-single-submodule.git",
      )
  }
}

class LocalRepoSingleSubmoduleJVMIntegTest :
  DescribeSpec({

    describe("LocalRepoSingleSubmoduleJVMTest").config(enabledIf = { isIntegTestEnabled() }) {
      /**
       * Submodule testing where we have a single submodule under the main git repo. */
      describe("GIVEN A LocalRepo with a single submodule") {
        val TOP1_COMMIT_JUST_ONE_SUBMODULE_NO_GRANDCHILDREN = "53173ff"

        val topDir =
          testPathMaker()
            .getBrandNewFolderInTmpDir("top1_")

        val top1LocalRepo =
          localRepoTestFactory()
            .cloneRepo(SingleSubmoduleTestConstants.Repos.top1.url, topDir)
        top1LocalRepo.createAndCheckoutNewBranch("test-single-submodule")
        top1LocalRepo.hardResetToCommit(TOP1_COMMIT_JUST_ONE_SUBMODULE_NO_GRANDCHILDREN)

        val singleSubmodule =
          TestDir(topDir.resolveDirectory("submodules/test-data-submodules-single-submodule"))

        it("WHEN repo is cloned THEN submodules should not be initialized") {
          singleSubmodule.repoNameFile.verifyDoesNotExist()
        }

        describe("WHEN submodules are initialized from top directory") {
          top1LocalRepo.initAndUpdateSubmodulesRecursively()

          it("THEN files from submodule are present") {
            singleSubmodule.repoNameFile.verifyExists()

            singleSubmodule.repoNameFile.readText().normalizeLineEndings() shouldBe "test-data-submodules-single-submodule\n"
          }

          it("THEN should not have extra file that was at later commit (testing that submodule is updated to precise commit)") {
            // Let's make sure that the submodule at main actually has the extra file
            // if we clone the sub-module directly.
            val tmpSubDirRepo =
              localRepoTestFactory()
                .cloneRepo(
                  SingleSubmoduleTestConstants.Repos.singleSubmodule.url,
                  testPathMaker()
                    .getBrandNewFolderInTmpDir("subDirInTmp"),
                )

            // The file should exist at default branch.
            tmpSubDirRepo
              .asDirectory()
              .resolve("extra_file.txt")
              .verifyExists()

            // While in our test, the file does not exist.
            singleSubmodule.dir
              .resolve("extra_file.txt")
              .verifyDoesNotExist()
          }
        }
      }

      describe("GIVEN LocalRepo that has a single submodule, which itself has a submodule top->sub->sub") {

        val topDir =
          testPathMaker()
            .getBrandNewFolderInTmpDir("top1_")

        val top1LocalRepo =
          localRepoTestFactory()
            .cloneRepo(SingleSubmoduleTestConstants.Repos.top1.url, topDir)
        top1LocalRepo.createAndCheckoutNewBranch("test-single-submodule")
        // At this commit the top1 has submodule that should have its own submodule.
        top1LocalRepo.hardResetToCommit("059279d")

        describe("AND submodules are initialized") {
          top1LocalRepo.initAndUpdateSubmodulesRecursively()
        }
      }
    }
  })
