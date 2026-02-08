package com.asgard.git.internal.localrepo

import com.asgard.core.data.value.ValType
import com.asgard.git.Constants
import com.asgard.git.GitTestConstants
import com.asgard.git.GitTestConstants.GitRepo.ThorgPrivateTestData
import com.asgard.git.exception.AsgardGitException
import com.asgard.git.testtools.TestFileWriter
import com.asgard.testTools.TestPathMaker
import com.asgard.testTools.extensionMethods.getSingleValByTypeOrThrow
import com.asgard.testTools.isIntegTestEnabled
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import java.io.File

private const val COMMIT_HASH_WHERE_FILE_WITH_NUMBER_CONTAINS_1 = "846ccb6a9e1363c0e41c7b8fc21edbc912a4fe7a"
private const val COMMIT_HASH_WHERE_FILE_WITH_NUMBER_CONTAINS_2 = "661657b18caa05c1b73193430033eb80cab37989"

/** Note: tests in this file are going to be cloning real repository not (mocked).
 *  And hence if there are issues you should be able to go to the files in
 *  your terminal to help with troubleshooting.*/
@OptIn(ExperimentalKotest::class)
class LocalRepoJVMTest :
  DescribeSpec({
    describe("LocalRepoJVMTest tests").config(enabledIf = {
      !Constants.DISABLED_LOCAL_REPO_INTEG_TEST && isIntegTestEnabled()
    }) {
      val localRepoFactory = localRepoTestFactory()

      describe("GIVEN private repository that should be accessible") {
        val sshPrivateRepo = GitTestConstants.THORG_PRIVATE_TEST_DATA_GIT_REPO_FOR_SSH
        val locallyClonedRepoDir =
          TestPathMaker.getBrandNewFolderInTmpDir().toDirectory()

        val localRepo =
          localRepoFactory.cloneRepo(
            sshPrivateRepo,
            locallyClonedRepoDir.path.absoluteNormalizedPathStr,
          )

        it("THEN Repository was cloned and expected file is there") {

          val expectedFile = locallyClonedRepoDir.resolve("thorg-test-data-private-test-file")
          expectedFile.verifyExists()

          expectedFile.readText() shouldContain "thorg-test-data-private-test-value"
        }

        it("THEN toString should contain the path to local repo") {
          localRepo.toString() shouldContain locallyClonedRepoDir.toString()
        }

        describe("getBranchesOriginatingFromCommit tests") {
          describe("WHEN getting branches originating from commit that exists") {
            val branches = localRepo.getBranchesOriginatingFromCommit("4bd1e93")

            val fullQualifiedNames = branches.map { it.fullyQualifiedReferenceName }.sorted()

            it("THEN contain expected branches") {
              fullQualifiedNames shouldBe
                listOf(
                  "refs/remotes/origin/branch-2",
                  "refs/remotes/origin/branch-3",
                  "refs/remotes/origin/branch-4",
                )
            }

            it("THEN not contain unexpected") {
              fullQualifiedNames shouldNotContain "refs/remotes/origin/branch-1"
            }
          }
        }

        describe("Simple Submodule tests") {

          localRepo.initAndUpdateSubmodules()

          val privateRepo2 = locallyClonedRepoDir.resolveDirectory("private-repo-2")
          val privateRepo2File = privateRepo2.resolve("private-repo-2-file")

          it("submodule dir should exist") {
            privateRepo2.shouldNotBeNull()
            privateRepo2.exists() shouldBe true
          }

          describe("File within submodule should") {

            it("Should exist") {
              privateRepo2File.shouldNotBeNull()

              privateRepo2File.exists() shouldBe true
            }

            it("Should contain expected data") {
              privateRepo2File.readText() shouldContain "private-repo-2-file-value"
            }
          }
        }

        describe("WHEN I create a new local branch with a name of branch that exists on origin") {
          // This should work since we are allowed to do what we like locally.
          localRepo.createAndCheckoutNewBranch("branch-that-exists-on-origin")

          it("THEN branch is at origin/main commit hash") {
            localRepo.currentCommitHash() shouldBe ThorgPrivateTestData.ExpectedHashes.OF_MAIN_BRANCH
          }

          describe("AND create a new file with some content and COMMIT it locally") {

            // This should also work since we are allowed to do what we like locally.
            val newFile = File(localRepo.absolutePathToRepoRoot()).resolve("new-file-created-locally.txt")
            newFile.writeText("some new text content for local file.")

            localRepo.addAllToStaging()
            localRepo.commitChanges("Added new file locally.")

            it(
              "HOWEVER WHEN I try to push these changes, THEN the push should throw DUE to this branch already being present with different content on origin.",
            ) {
              val exception =
                shouldThrow<AsgardGitException> {
                  localRepo.pushCurrentBranchToOriginRemote()
                }

              exception.stackTraceToString().shouldContain("Push rejected")
            }
          }
        }

        describe("addAllToStaging()") {
          it("WHEN called multiple times in a row does not throw exception") {
            localRepo.addAllToStaging()
            localRepo.addAllToStaging()
          }

          it("WHEN repo is clean and called multiple times in a row does not throw excpetion") {

            localRepo.addAllToStaging()
            localRepo.hardResetToCommit("HEAD")

            localRepo.status().isClean shouldBe true

            localRepo.addAllToStaging()
            localRepo.addAllToStaging()
          }
        }

        describe("And I create and checkout a new branch") {
          val newBranchName = "test-branch-" + System.currentTimeMillis()
          localRepo.createAndCheckoutNewBranch(newBranchName)

          it("THEN branch is created with expected name") {
            localRepo.currentBranchName() shouldBe newBranchName
          }

          describe("And I add a file, commit, and push this file.") {
            val expectedTestFileContent = System.currentTimeMillis().toString()

            val separateLocalRepo =
              localRepoFactory.cloneRepo(
                sshPrivateRepo,
                TestPathMaker.getBrandNewFolderInTmpDir().toString(),
              )
            separateLocalRepo.createAndCheckoutNewBranch(localRepo.currentBranchName())

            TestFileWriter.writeToFile(
              localRepo.absolutePathToRepoRoot() + "/added-by-test-file-1",
              expectedTestFileContent,
            )

            localRepo.addAllToStaging()
            localRepo.commitChanges("Added file by test: $expectedTestFileContent")
            localRepo.pushCurrentBranchToOriginRemote()

            describe("WHEN I pull separate local repo") {
              separateLocalRepo.pullCurrentBranchFromOriginRemote()

              it("THEN test file is found") {
                val expectedFile = File(separateLocalRepo.absolutePathToRepoRoot() + "/added-by-test-file-1")

                val failMsg =
                  "Did not find file at: ${expectedFile.absolutePath}, " +
                    "in the separate local repo: ${separateLocalRepo.absolutePathToRepoRoot()} ." +
                    "While the file was pushed from the local repo: ${localRepo.absolutePathToRepoRoot()}."

                assert(expectedFile.exists()) {
                  failMsg
                }

                expectedFile.readText() shouldBe expectedTestFileContent
              }
            }

            describe("WHEN I clone the remote into new folder") {
              val reclonedLocalRepo =
                localRepoFactory.cloneRepo(
                  sshPrivateRepo,
                  TestPathMaker.getBrandNewFolderInTmpDir().toString(),
                )

              it("Test file is not found by default") {
                val expectedFile = File(reclonedLocalRepo.absolutePathToRepoRoot() + "/added-by-test-file-1")
                assert(!expectedFile.exists())
              }

              describe("WHEN I switch to test branch") {
                reclonedLocalRepo.checkoutBranchThatExists("origin/$newBranchName")

                it("THEN test file is found") {
                  val expectedFile = File(reclonedLocalRepo.absolutePathToRepoRoot() + "/added-by-test-file-1")
                  assert(expectedFile.exists())

                  expectedFile.readText() shouldBe expectedTestFileContent
                }
              }
            }

            it("THEN branch is deleted from origin without throwing exception") {
              localRepo.deleteBranchAtOrigin(newBranchName)
            }
          }
        }

        describe("WHEN I access existing local repository.") {
          val preclonedRepo = localRepoFactory.openLocalRepo(localRepo.absolutePathToRepoRoot())

          describe("I am able to switch to different branch.") {
            val newBranchName = "test-branch-pre-cloned-repo-" + System.currentTimeMillis()
            preclonedRepo.createAndCheckoutNewBranch(newBranchName)

            // Write file
            val expectedTestFileContent = System.currentTimeMillis().toString()
            TestFileWriter.writeToFile(
              preclonedRepo.absolutePathToRepoRoot() + "/added-by-precloned-repo-TEST-file",
              expectedTestFileContent,
            )

            preclonedRepo.addAllToStaging()
            preclonedRepo.commitChanges("Added file by test.")

            it("THEN I am able to push changes to origin without exception being thrown.") {
              preclonedRepo.pushCurrentBranchToOriginRemote()
            }

            it("THEN I am able to delete branch from origin") {
              preclonedRepo.deleteBranchAtOrigin(newBranchName)
            }
          }
        }

        describe("getCommitMessageAtCommit() Testing getting commit message") {
          it("THEN commit message should be returned") {
            localRepo.getCommitMessageAtCommit(COMMIT_HASH_WHERE_FILE_WITH_NUMBER_CONTAINS_1) shouldContain
              "This commit has 1 in file-with-number.txt"
          }

          it("THEN commit message should be returned") {
            localRepo.getCommitMessageAtCommit(COMMIT_HASH_WHERE_FILE_WITH_NUMBER_CONTAINS_2) shouldContain
              "This commit has 2 in file-with-number.txt"
          }
        }

        describe("getCommitMessageAtHEAD()") {
          it("THEN commit message should be returned") {
            localRepo.addAllToStaging()
            localRepo.hardResetToCommit(COMMIT_HASH_WHERE_FILE_WITH_NUMBER_CONTAINS_2)
            localRepo.getCommitMessageAtHEAD() shouldContain "This commit has 2 in file-with-number.txt"

            localRepo.addAllToStaging()
            localRepo.hardResetToCommit(COMMIT_HASH_WHERE_FILE_WITH_NUMBER_CONTAINS_1)
            localRepo.getCommitMessageAtHEAD() shouldContain "This commit has 1 in file-with-number.txt"
          }
        }

        describe("Testing resetting") {

          describe("WHEN I reset hard") {
            it("THEN file contents should change") {
              localRepo.hardResetToCommit(COMMIT_HASH_WHERE_FILE_WITH_NUMBER_CONTAINS_1)

              localRepo
                .asDirectory()
                .resolve("file-with-number.txt")
                .readText() shouldContain "1"

              localRepo.hardResetToCommit(COMMIT_HASH_WHERE_FILE_WITH_NUMBER_CONTAINS_2)

              localRepo
                .asDirectory()
                .resolve("file-with-number.txt")
                .readText() shouldContain "2"
            }

            it("THEN the status should be clean") {
              localRepo.status().isClean shouldBe true
            }
          }

          describe("WHEN I reset soft") {
            localRepo.hardResetToCommit(COMMIT_HASH_WHERE_FILE_WITH_NUMBER_CONTAINS_1)
            localRepo.softResetToCommit(COMMIT_HASH_WHERE_FILE_WITH_NUMBER_CONTAINS_2)

            it("THEN file contents should remain the same") {
              localRepo
                .asDirectory()
                .resolve("file-with-number.txt")
                .readText() shouldContain "1"
            }

            it("THEN the status should reflect that we arent in sync with commit hash") {
              val status = localRepo.status()
              status.isClean shouldBe false
              status.uncommittedFiles.size shouldBe 1
              status.uncommittedFiles.first().relativePath shouldBe "file-with-number.txt"
            }
          }

          describe("WHEN I try to hard reset to commit that does not exist") {
            localRepo.hardResetToCommit(COMMIT_HASH_WHERE_FILE_WITH_NUMBER_CONTAINS_1)

            it("THEN exception is thrown") {
              val exception =
                shouldThrow<AsgardGitException> {
                  localRepo.hardResetToCommit("this-commit-does-not-exist")
                }

              exception
                .getSingleValByTypeOrThrow(ValType.GIT_COMMIT_HASH)
                .value
                .toString() shouldContain "this-commit-does-not-exist"
            }

            it("THEN we stay at the same commit") {
              localRepo.currentCommitHash() shouldBe COMMIT_HASH_WHERE_FILE_WITH_NUMBER_CONTAINS_1
            }

            it("THEN the status stays clean") {
              localRepo.status().isClean shouldBe true
            }
          }

          describe("WHEN I try to soft reset to commit that does not exist") {
            localRepo.hardResetToCommit(COMMIT_HASH_WHERE_FILE_WITH_NUMBER_CONTAINS_1)

            it("THEN exception is thrown") {
              val exception =
                shouldThrow<AsgardGitException> {
                  localRepo.softResetToCommit("this-commit-does-not-exist")
                }

              exception
                .getSingleValByTypeOrThrow(ValType.GIT_COMMIT_HASH)
                .value
                .toString() shouldContain "this-commit-does-not-exist"
            }

            it("THEN we stay at the same commit") {
              localRepo.currentCommitHash() shouldBe COMMIT_HASH_WHERE_FILE_WITH_NUMBER_CONTAINS_1
            }

            it("THEN the status stays clean") {
              localRepo.status().isClean shouldBe true
            }
          }
        }
      }

      describe("GIVEN private repository that should NOT be accessible") {
        it("THEN Exception is thrown") {
          val locallyClonedRepo = TestPathMaker.getBrandNewFolderInTmpDir()

          val exception =
            kotlin
              .runCatching {
                localRepoFactory.cloneRepo(
                  GitTestConstants.THORG_VAULT_REPO,
                  locallyClonedRepo.toString(),
                )
              }.exceptionOrNull()

          exception.shouldNotBeNull()
          assert(exception is AsgardGitException)
        }
      }
    }
  })
