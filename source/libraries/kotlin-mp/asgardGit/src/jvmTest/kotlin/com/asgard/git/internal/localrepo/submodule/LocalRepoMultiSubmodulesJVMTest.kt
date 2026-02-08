package com.asgard.git.internal.localrepo.submodule

import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.core.file.Directory
import com.asgard.core.file.toJavaFile
import com.asgard.git.LocalRepo
import com.asgard.git.internal.getRelativeSubmodulesPaths
import com.asgard.git.internal.getSubmodulePaths
import com.asgard.git.internal.localrepo.localRepoTestFactory
import com.asgard.git.internal.localrepo.submodule.MultiSubmoduleTestConstants.Commits
import com.asgard.git.internal.localrepo.submodule.MultiSubmoduleTestConstants.Repos.sub1subA
import com.asgard.git.internal.localrepo.submodule.MultiSubmoduleTestConstants.Repos.sub1subB
import com.asgard.git.internal.localrepo.verifyStatusIsClean
import com.asgard.git.internal.localrepo.verifyStatusIsDirty
import com.asgard.testTools.testPathMaker
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.throwable.shouldHaveCause
import org.eclipse.jgit.api.Git

private data class CommitHashes(
  val top1: String,
  val sub1: String,
  val sub1subA: String,
  val sub1subB: String,
  val sub2: String,
)

private object MultiSubmoduleTestConstants {
  object Repos {
    val top1 =
      SubmoduleTestRepo(
        "git@github.com:thorg-dev-test-access/test-data-submodules-top1.git",
      )
    val sub1 =
      SubmoduleTestRepo(
        "git@github.com:thorg-dev-test-access/test-data-submodules-sub1.git",
      )
    val sub2 =
      SubmoduleTestRepo(
        "git@github.com:thorg-dev-test-access/test-data-submodules-sub2.git",
      )
    val sub1subA =
      SubmoduleTestRepo(
        "git@github.com:thorg-dev-test-access/test-data-submodules-sub1-subA.git",
      )
    val sub1subB =
      SubmoduleTestRepo(
        "git@github.com:thorg-dev-test-access/test-data-submodules-sub1-subB.git",
      )
  }

  object Commits {
    /**
     * ## Not Initialized
     * When submodules are not initialized the file structure of
     * test-data-submodules-top1 will look like:
     * ```
     * mac> cd test-data-submodules-top1/
     * mac> tree
     * .
     * ├── README.md
     * ├── repo_name.txt
     * └── submodules
     *     ├── test-data-submodules-sub1
     *     └── test-data-submodules-sub2
     *
     * 4 directories, 2 files
     * ```
     *
     * ## Initialized
     * When submodules are initialized the file structure of
     * test-data-submodules-top1 will look like:
     * ```
     * mac> tree
     * .
     * ├── README.md
     * ├── repo_name.txt
     * └── submodules
     *     ├── test-data-submodules-sub1
     *     │   ├── README.md
     *     │   ├── repo_name.txt
     *     │   └── submodules
     *     │       ├── test-data-submodules-sub1-subA
     *     │       │   ├── README.md
     *     │       │   └── repo_name.txt
     *     │       └── test-data-submodules-sub1-subB
     *     │           ├── README.md
     *     │           └── repo_name.txt
     *     └── test-data-submodules-sub2
     *         ├── README.md
     *         └── repo_name.txt
     * ```
     * */
    val basic =
      CommitHashes(
        top1 = "ea19138",
        sub1 = "524cb1d",
        sub1subA = "8b9fe5a",
        sub1subB = "1d978e2",
        sub2 = "5400820",
      )
  }
}

class Sub1TestDir(
  private val sub1Dir: Directory,
) : TestDir(sub1Dir) {
  val subA =
    TestDir(sub1Dir.resolveDirectory("submodules/test-data-submodules-sub1-subA"))
  val subB =
    TestDir(sub1Dir.resolveDirectory("submodules/test-data-submodules-sub1-subB"))
}

class Top1TestDir(
  private val top1Dir: Directory,
) : TestDir(top1Dir) {
  val sub1TestDir = Sub1TestDir(top1Dir.resolveDirectory("submodules/test-data-submodules-sub1"))
  val sub2TestDir = TestDir(top1Dir.resolveDirectory("submodules/test-data-submodules-sub2"))
}

/**
 * Test cases focusing on submodule processing. This test case
 * has nested submodules. Look at related note for visualization:
 *
 * [[ tm.doc.internal.kotlin.libs.our.asgardGit.class.LocalRepo.tests.submodule-related ]]
 * thorg://notes/6jv8gaaf85nie23rta6boum/
 *
 * If this test fails it is likely easier to work with
 * [[LocalRepoSingleSubmoduleJVMIntegTest]] first.
 * */
@Suppress("UNUSED_EXPRESSION")
class LocalRepoMultiSubmodulesJVMTest :
  DescribeSpec({
    if (false) {
      // [[ tm.bug.unresolved.submodules-and-symlinked-top-dirs ]]
      // thorg://notes/kg9oke0ox0yxigmpu1l4v32/
      describe("GIVEN a top level repo that contains multiple submodules") {
        val topDir = testPathMaker().getBrandNewFolderInTmpDir("top1_")

        val top1 =
          localRepoTestFactory()
            .cloneRepo(MultiSubmoduleTestConstants.Repos.top1.url, topDir)

        top1.createAndCheckoutNewBranch("test-run")
        top1.hardResetToCommit(Commits.basic.top1)

        val top1AsDir = top1.asDirectory()

        val top1TestDir = Top1TestDir(top1AsDir)

        describe("WHEN un-initialized submodules") {
          it("By default files from submodule repos are not there.") {
            top1TestDir.sub1TestDir.dir.verifyExists()
            top1TestDir.sub2TestDir.dir.verifyExists()

            top1TestDir.sub1TestDir.repoNameFile.verifyDoesNotExist()
            top1TestDir.sub2TestDir.repoNameFile.verifyDoesNotExist()
          }

          describe("Tests: Repository Extension methods related to submodules") {
            val topRepoJGitRaw = Git.open(topDir.toFile().toJavaFile()).repository

            it("getRelativeSubmodulesPaths() tests") {

              topRepoJGitRaw.getRelativeSubmodulesPaths() shouldBe
                listOf(
                  "submodules/test-data-submodules-sub1",
                  "submodules/test-data-submodules-sub2",
                )
            }

            it("getSubmodulePaths() tests") {
              topRepoJGitRaw.getSubmodulePaths() shouldBe
                listOf(
                  top1TestDir.sub1TestDir.dir.path,
                  top1TestDir.sub2TestDir.dir.path,
                )
            }
          }

          it("path to repo top repo is as expected") {
            top1.absolutePathToRepoRoot() shouldBe topDir.absoluteNormalizedPathStr
          }

          it("submodules() should throw since there is mismatch") {
            shouldThrow<AsgardBaseException> {
              top1.submodules()
            }.apply {
              shouldHaveCause {
                it.message?.contains("desired cause message") ?: false
              }
            }
          }
        }

        describe("WHEN initialized submodules") {

          describe("Once repo is initialized for submodules") {
            top1.initAndUpdateSubmodulesRecursively()

            it("Then submodule files are there and contain expected data") {
              top1TestDir.sub1TestDir.repoNameFile.verifyExists()
              top1TestDir.sub1TestDir.repoNameFile.readText() shouldBe
                MultiSubmoduleTestConstants.Repos.sub1.repoNameExpectedFileContent

              top1TestDir.sub2TestDir.repoNameFile.verifyExists()
              top1TestDir.sub2TestDir.repoNameFile.readText() shouldBe
                MultiSubmoduleTestConstants.Repos.sub2.repoNameExpectedFileContent
            }

            describe("Then nested submodule files are there as well") {
              val sub1 = top1TestDir.sub1TestDir

              it("sub1subA") {
                sub1.subA.repoNameFile.verifyExists()

                sub1.subA.repoNameFile.readText() shouldBe sub1subA.repoNameExpectedFileContent
              }

              it("sub1subB") {
                sub1.subB.repoNameFile.verifyExists()

                sub1.subB.repoNameFile.readText() shouldBe sub1subB.repoNameExpectedFileContent
              }
            }

            describe("interacting with submodules() ") {
              val sub1 = top1.submodules()[0]
              sub1.asDirectory().resolve("repo_name.txt").readText() shouldBe
                MultiSubmoduleTestConstants.Repos.sub1.repoNameExpectedFileContent

              val sub1A = sub1.submodules()[0]
              sub1A.asDirectory().path.contains("sub1-subA") shouldBe true

              describe("Without changing state") {
                it("should be able to get submodules()") {
                  val submodules = top1.submodules()

                  submodules.size shouldBe 2

                  submodules[0].absolutePathToRepoRoot() shouldBe top1TestDir.sub1TestDir.dir.absoluteNormalizedPathStr
                  submodules[1].absolutePathToRepoRoot() shouldBe top1TestDir.sub2TestDir.dir.absoluteNormalizedPathStr
                }

                describe("WHEN initializing again") {
                  top1.initAndUpdateSubmodulesRecursively()

                  it("THEN nothing changes") {
                    val submodules = top1.submodules()

                    submodules.size shouldBe 2

                    submodules[0].absolutePathToRepoRoot() shouldBe
                      top1TestDir.sub1TestDir.dir.absoluteNormalizedPathStr
                    submodules[1].absolutePathToRepoRoot() shouldBe
                      top1TestDir.sub2TestDir.dir.absoluteNormalizedPathStr
                  }
                }

                it("should be able to get expected commits()") {
                  Commits.basic.mustMatch(top1)
                }
              }

              describe("A clean status on start (Validation of how status reflects up the chain)") {
                val startCommitSub1A = sub1A.currentCommitHash()

                top1.verifyStatusIsClean()
                sub1.verifyStatusIsClean()
                sub1A.verifyStatusIsClean()

                describe("A file is added to the nested submodule") {
                  sub1A
                    .asDirectory()
                    .resolve("some-new-file.txt")
                    .writeText("some content")

                  it("The status should be dirty") {
                    top1.verifyStatusIsDirty()
                    sub1.verifyStatusIsDirty()
                    sub1A.verifyStatusIsDirty()
                  }

                  describe("Changes are committed") {
                    sub1A.addAllToStaging()
                    sub1A.commitChanges("Added new file to sub1A")
                    val dirtyCommit = sub1A.currentCommitHash()

                    it("Status of sub1A should be clean but others remain dirty") {
                      top1.verifyStatusIsDirty()
                      sub1.verifyStatusIsDirty()
                      sub1A.verifyStatusIsClean()
                    }

                    describe("The commit on sub1A is reset") {
                      sub1A.hardResetToCommit(startCommitSub1A)

                      it("All statuses should be clean") {
                        top1.verifyStatusIsClean()
                        sub1.verifyStatusIsClean()
                        sub1A.verifyStatusIsClean()
                      }
                    }

                    describe("WHEN we go back to dirty commit") {
                      sub1A.hardResetToCommit(dirtyCommit)

                      it("THEN holder repo statuses are dirty") {
                        top1.verifyStatusIsDirty()
                        sub1.verifyStatusIsDirty()
                        sub1A.verifyStatusIsClean()
                      }

                      describe("WHEN we re-initilize top submodule") {
                        top1.initAndUpdateSubmodulesRecursively()

                        it("THEN all statuses are clean") {
                          top1.verifyStatusIsClean()
                          sub1.verifyStatusIsClean()
                          sub1A.verifyStatusIsClean()
                        }

                        it("THEN sub1A is back to original commit") {
                          sub1A.currentCommitHash() shouldBe startCommitSub1A
                        }
                      }
                    }
                  }
                }
              }

              describe("NOW we will test switching to new commit at top dir.") {

                val extraFileInSub1A =
                  top1TestDir.sub1TestDir.subA.dir
                    .resolve("extra_file.txt")

                it("extra file in sub1A does not exist with originally tested top1 commit") {
                  extraFileInSub1A.verifyDoesNotExist()
                }

                describe(
                  "WHEN we switch to a commit in top dir that is linked " +
                    "to sub1A (sub sub module) having an extra file",
                ) {
                  top1.hardResetToCommit("2fdb741")

                  extraFileInSub1A.verifyDoesNotExist(
                    "Just by hard reset on top the file in sub module not exist yet. " +
                      "Update of submodules is needed.",
                  )
                  top1.initAndUpdateSubmodulesRecursively()

                  it("THEN extra file in sub1A exists") {
                    extraFileInSub1A.verifyExists()
                  }
                }
              }
            }
          }
        }
      }
    }
  })

private suspend fun CommitHashes.mustMatch(top1: LocalRepo) {
  top1.currentCommitHash() shouldContain this.top1

  val submodules = top1.submodules()

  submodules.size shouldBe 2

  // Submodule 1
  submodules[0].currentCommitHash() shouldContain this.sub1

  // Submodule 1 submodules.
  val sub1Submodules = submodules[0].submodules()
  sub1Submodules.size shouldBe 2
  sub1Submodules[0].currentCommitHash() shouldContain this.sub1subA
  sub1Submodules[1].currentCommitHash() shouldContain this.sub1subB

  // Submodule 2
  submodules[1].currentCommitHash() shouldContain this.sub2
}
