package com.thorg.core.data.impl

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.orchestration.impl.ThorgKernelTestFactory
import com.thorg.core.testing.TestDataCommit
import com.thorg.core.testutil.TF
import com.thorg.core.testutil.setStateTo
import com.thorg.core.testutil.shouldHaveNoteFileWithFileName
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import io.kotest.common.ExperimentalKotest
import io.kotest.common.runBlocking
import io.kotest.matchers.shouldBe
import kotlin.test.assertNotNull

private val gitDrivenTester =
  runBlocking {
    TF.gitDrivenTester("WorkspaceFactoryImplTest")
  }

@OptIn(ExperimentalKotest::class)
class WorkspaceFactoryImplIntegTest :
  ThorgKernelDescribeSpec(
    {

      describe("instantiateUnparsedWorkspace").config(enabledIf = { isIntegTestEnabled() }) {
        /**
         * Dendron self contained vaults: https://wiki.dendron.so/notes/o4i7a81j778jyh7wql0nacb/
         * - Self contained vaults keep their notes under the notes folder.
         * - When you add a new vault when using self-contained vaults,
         *   the new vault will go under the dependencies' folder.
         * */
        describe("GIVEN workspace with 2 vaults (1 simple, 1 selfContained)") {
        }

        val workspace = kernel.workspace()

        it("should return a Workspace") {
          assertNotNull(workspace)
        }

        describe("check vault parsing") {
          it("should have 2 vaults") {
            workspace.getVaults().size.shouldBe(2)
          }

          describe("check simpleVault1") {
            val simpleVault1 = workspace.getVaults()[0]

            it("expected simpleVault1 name") {
              simpleVault1.name.shouldBe("simpleVault1")
            }

            it("expected simpleVault1 directory") {
              simpleVault1.directory.shouldBe(
                gitDrivenTester.repoDirectory().resolveDirectory("simpleVault1"),
              )
            }

            describe("check note file names") {
              it("should have 3 notes") {
                simpleVault1.noteCandidateFiles().size.shouldBe(3)
              }

              it("Verify names of files") {
                simpleVault1.shouldHaveNoteFileWithFileName("root.md")
                simpleVault1.shouldHaveNoteFileWithFileName("simpleVault1-top.h2-stub.h3.md")
                simpleVault1.shouldHaveNoteFileWithFileName("simpleVault1-top.md")
              }
            }
          }

          describe("check selfContainedVault1") {
            val selfContainedVault1 = workspace.getVaults()[1]

            it("expected selfContainedVault1 name") {
              selfContainedVault1.name.shouldBe(selfContainedVault1.directory.name)
            }

            it("expected selfContainedVault1 directory") {
              selfContainedVault1.directory.shouldBe(
                gitDrivenTester.repoDirectory().resolveDirectory("dependencies/localhost/selfContainedVault1/notes"),
              )
            }

            describe("check note file names") {
              it("should have 2 notes + root note") {
                selfContainedVault1.noteCandidateFiles().size.shouldBe(3)
              }

              it("Verify names of files") {
                selfContainedVault1.shouldHaveNoteFileWithFileName("selfContainedVault1-top.h2-stub.h3.md")
                selfContainedVault1.shouldHaveNoteFileWithFileName("selfContainedVault1-top.md")
                selfContainedVault1.shouldHaveNoteFileWithFileName("root.md")
              }
            }
          }
        }
      }
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTest(
        kernelFactoryMethod = {
          gitDrivenTester.setStateTo(TestDataCommit.LIGHT_2_VAULT_WORKSPACE_WITH_SELF_CONTAINED)

          val kernel =
            ThorgKernelTestFactory.createStartedKernel(
              DirectoryWorkspace.standard(
                gitDrivenTester.repo.asDirectory().path,
              ),
            )
          kernel
        },
      ),
  )
