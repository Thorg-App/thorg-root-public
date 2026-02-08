package com.thorg.core.orchestration.impl.thorg_kernel_impl

import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.workspaceState.WorkspaceStateMarker
import com.thorg.core.testing.TestDataCommit
import com.thorg.core.testutil.singleNoteByNameInVault
import com.thorg.test.integsetup.KernelInstanceHolderForTest
import com.thorg.test.integsetup.ThorgKernelTestSetup
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.shouldBe

@OptIn(ExperimentalKotest::class)
class ThorgKernelImplToAtLeastHierarchyIsReadyScenario2IntegTest :
  AsgardDescribeSpec({

    afterSpec {
      KernelInstanceHolderForTest.close()
    }

    describe("initialization").config(enabledIf = { isIntegTestEnabled() }) {

      describe("GIVEN workspace VAULT1_A1_A2_A3__VAULT2_A1_A2_A3 initialized to at least HierarchyIsReady") {
        val thorgKernel =
          ThorgKernelTestSetup.startKernelWaitFor(
            TestDataCommit.VAULT1_A1_A2_A3__VAULT2_A1_A2_A3,
            listOf(WorkspaceStateMarker.ReadyForNoteCreation),
            "ThorgKernelImplToAtLeastHierarchyIsReadyScenario2IntegTest",
            thorgTestContext = ThorgTestContext.empty(),
          )
        KernelInstanceHolderForTest.registerThrowIfNonClosedExists(thorgKernel)

        val workspace = thorgKernel.workspace()

        val a1_vault1 = workspace.singleNoteByNameInVault("a1", "vault1")
        val a1_vault2 = workspace.singleNoteByNameInVault("a1", "vault2")

        val a2_vault1 = workspace.singleNoteByNameInVault("a1.a2", "vault1")
        val a2_vault2 = workspace.singleNoteByNameInVault("a1.a2", "vault2")

        val a3_vault1 = workspace.singleNoteByNameInVault("a1.a2.a3", "vault1")
        val a3_vault2 = workspace.singleNoteByNameInVault("a1.a2.a3", "vault2")

        describe("a1_vault1") {
          it("a1_vault1 should have expected title") {
            a1_vault1.title shouldBe "vault1_A1"
          }

          it("a1_vault1 should not have parents") {
            a1_vault1.parents().size shouldBe 0
          }

          it("a1_vault1 should have a2 as child") {
            a1_vault1.children() shouldContainAll listOf(a2_vault1, a2_vault2)
          }

          it("should have 2 children") {
            a1_vault1.children().size shouldBe 2
          }

          it("should not be stub") {
            a1_vault1.isStub shouldBe false
          }
        }

        describe("a1_vault2") {
          it("a1_vault2 should have expected title") {
            a1_vault2.title shouldBe "vault2_A1"
          }

          it("a1_vault2 should not have parents") {
            a1_vault2.parents().size shouldBe 0
          }

          it("a1_vault2 should have a2 as child") {
            a1_vault2.children() shouldContainAll listOf(a2_vault1, a2_vault2)
          }

          it("a1_vault2 should have 2 children") {
            a1_vault2.children().size shouldBe 2
          }

          it("should not be stub") {
            a1_vault1.isStub shouldBe false
          }
        }

        describe("a2_vault1") {
          it("should have expected title") {
            a2_vault1.title shouldBe "vault1_A2"
          }

          it("should contain parents a1_vault1 and a1_vault2") {
            a2_vault1.parents() shouldContainAll listOf(a1_vault1, a1_vault2)
          }

          it("should have 2 parents") {
            a2_vault1.parents().size shouldBe 2
          }

          it("should not be stub") {
            a1_vault1.isStub shouldBe false
          }

          it("should have a3 children") {
            a2_vault1.children() shouldContainAll listOf(a3_vault1, a3_vault2)
          }

          it("should have 2 children") {
            a2_vault1.children().size shouldBe 2
          }
        }

        describe("a2_vault2") {
          it("should have expected title") {
            a2_vault2.title shouldBe "vault2_A2"
          }

          it("should contain parents a1_vault1 and a1_vault2") {
            a2_vault2.parents() shouldContainAll listOf(a1_vault1, a1_vault2)
          }

          it("should have 2 parents") {
            a2_vault2.parents().size shouldBe 2
          }

          it("should not be stub") {
            a2_vault2.isStub shouldBe false
          }

          it("should have a3 children") {
            a2_vault2.children() shouldContainAll listOf(a3_vault1, a3_vault2)
          }

          it("should have 2 children") {
            a2_vault2.children().size shouldBe 2
          }
        }

        describe("a3_vault1") {
          it("should have expected title") {
            a3_vault1.title shouldBe "vault1_A3"
          }

          it("should contain parents a2_vault1 and a2_vault2") {
            a3_vault1.parents() shouldContainAll listOf(a2_vault1, a2_vault2)
          }

          it("should have 2 parents") {
            a3_vault1.parents().size shouldBe 2
          }

          it("should not be stub") {
            a3_vault1.isStub shouldBe false
          }

          it("should not have children") {
            a3_vault1.children().size shouldBe 0
          }
        }

        describe("a3_vault2") {
          it("should have expected title") {
            a3_vault2.title shouldBe "vault2_A3"
          }

          it("should contain parents a2_vault1 and a2_vault2") {
            a3_vault2.parents() shouldContainAll listOf(a2_vault1, a2_vault2)
          }

          it("should have 2 parents") {
            a3_vault2.parents().size shouldBe 2
          }

          it("should not be stub") {
            a3_vault2.isStub shouldBe false
          }

          it("should not have children") {
            a3_vault2.children().size shouldBe 0
          }
        }
      }
    }
  })
