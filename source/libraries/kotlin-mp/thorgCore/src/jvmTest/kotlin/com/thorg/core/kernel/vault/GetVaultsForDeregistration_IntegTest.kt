package com.thorg.core.kernel.vault

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.testExtensions.createNewNote
import com.thorg.core.visitHistory.awaitUnfocusWriteCompletionAndKernelToSettle
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.core.visitHistory.visitForTest
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ConfigOverrides
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe

/**
 * Integration tests for [kernel.api.vault.getVaultsForDeregistration].
 *
 * Tests that vaults are returned in reverse order of recent usage:
 * least recently used first (most likely to deregister), most recently used last.
 */
@OptIn(ExperimentalKotest::class)
class GetVaultsForDeregistration_IntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("GIVEN 2 vaults").config(isIntegTestEnabled()) {
        kernel.vaults().size shouldBe 2

        val vault1 = kernel.vaults().first()
        val vault2 = kernel.vaults().last()

        val note1 = kernel.createNewNote("deregister_test_note1", vault = vault1)
        val note2 = kernel.createNewNote("deregister_test_note2", vault = vault2)
        awaitKernelSettled()

        describe("WHEN vault-1 was last visited (most recent)") {
          kernel.visitHistoryService.visitForTest(note2)
          kernel.visitHistoryService.visitForTest(note1)
          kernel.awaitUnfocusWriteCompletionAndKernelToSettle()

          val vaultsForDeregistration = kernel.api.vault.getVaultsForDeregistration()

          it("THEN vault-2 appears first (least recent, most likely to deregister)") {
            vaultsForDeregistration.size shouldBe 2
            vaultsForDeregistration[0] shouldBe vault2
            vaultsForDeregistration[1] shouldBe vault1
          }
        }

        describe("WHEN vault-2 was last visited (most recent)") {
          kernel.visitHistoryService.visitForTest(note1)
          kernel.visitHistoryService.visitForTest(note2)
          kernel.awaitUnfocusWriteCompletionAndKernelToSettle()

          val vaultsForDeregistration = kernel.api.vault.getVaultsForDeregistration()

          it("THEN vault-1 appears first (least recent, most likely to deregister)") {
            vaultsForDeregistration.size shouldBe 2
            vaultsForDeregistration[0] shouldBe vault1
            vaultsForDeregistration[1] shouldBe vault2
          }
        }
      }
    },
    config =
      ThorgKernelDescribeSpecConfig.forIntegTest(
        thorgTestContext =
          ThorgTestContext(
            configOverrides =
              ConfigOverrides(
                visitationHistoryConfig =
                  VisitationHistoryConfigImpl(
                    minVisitationMillis = 0L,
                    autoUnfocusTtlMillis = 180_000L,
                  ),
              ),
          ),
      ),
  )
