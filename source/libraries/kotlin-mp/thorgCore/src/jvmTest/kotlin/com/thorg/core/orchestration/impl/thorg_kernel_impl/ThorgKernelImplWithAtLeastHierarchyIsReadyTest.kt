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
class ThorgKernelImplWithAtLeastHierarchyIsReadyTest :
  AsgardDescribeSpec({

    afterSpec {
      KernelInstanceHolderForTest.close()
    }

    describe("ThorgKernelImplTest").config(isIntegTestEnabled()) {
      describe("GIVEN workspace VAULT1_A1_A3__VAULT2_A1_A3 initialized to at least HierarchyIsReady") {
        val thorgKernel =
          ThorgKernelTestSetup.startKernelWaitFor(
            TestDataCommit.VAULT1_A1_A3__VAULT2_A1_A3,
            listOf(WorkspaceStateMarker.ReadyForNoteCreation),
            "ThorgKernelImplWithAtLeastHierarchyIsReadyTest",
            thorgTestContext = ThorgTestContext.empty(),
          )
        KernelInstanceHolderForTest.registerThrowIfNonClosedExists(thorgKernel)

        val workspace = thorgKernel.workspace()

        it("workspace should have expected status") {
          workspace.doesEncompassState(WorkspaceStateMarker.ReadyForNoteCreation) shouldBe true
        }

        val a1_vault1 = workspace.singleNoteByNameInVault("a1", "vault1")
        val a1_vault2 = workspace.singleNoteByNameInVault("a1", "vault2")

        val stub = a1_vault1.children().first()

        val a3_vault1 = workspace.singleNoteByNameInVault("a1.a2.a3", "vault1")
        val a3_vault2 = workspace.singleNoteByNameInVault("a1.a2.a3", "vault2")

        describe("check stub by itself") {
          it("Check that that stub is marked as stub") {
            stub.isStub shouldBe true
          }

          it("Check that stub has expected title") {
            stub.title shouldBe "a2"
          }
        }

        describe("check the created stub from a1 perspective") {

          it("a1 from vault1 and a2 from vault2 should parent the same instance stub note") {
            a1_vault1.children() shouldBe a1_vault2.children()

            a1_vault1.children().size shouldBe 1

            // Check that the stubs aren't just equal, but they are the same object.
            (a1_vault1.children().first() === a1_vault2.children().first()) shouldBe true
          }

          it("Check that stub has expected parents") {
            stub.parents() shouldContainAll listOf(a1_vault1, a1_vault2)

            stub.parents().size shouldBe 2
          }
        }

        describe("check created stub from a3 perspective") {
          it("stub has a3 children") {
            stub.children() shouldContainAll listOf(a3_vault1, a3_vault2)

            stub.children().size shouldBe 2
          }

          it("a3 from vault1 should contain stub as only parent") {
            a3_vault1.parents() shouldContainAll listOf(stub)
            a3_vault1.parents().size shouldBe 1
          }

          it("a3 from vault2 should contain stub as only parent") {
            a3_vault2.parents() shouldContainAll listOf(stub)
            a3_vault2.parents().size shouldBe 1
          }
        }

        it("a1 should have expected title") {
          a1_vault1.title shouldBe "vault1_A1"
        }

        it("a1 should not have parents") {
          a1_vault1.parents().size shouldBe 0
          a1_vault2.parents().size shouldBe 0
        }

        it("a3 should not have children") {
          a3_vault1.children().size shouldBe 0
          a3_vault2.children().size shouldBe 0
        }
      }
    }
  })
