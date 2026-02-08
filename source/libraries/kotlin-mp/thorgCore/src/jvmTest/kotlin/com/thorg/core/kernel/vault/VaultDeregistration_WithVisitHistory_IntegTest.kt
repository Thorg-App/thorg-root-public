package com.thorg.core.kernel.vault

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.testExtensions.createNewNote
import com.thorg.core.visitHistory.awaitUnfocusWriteCompletionAndKernelToSettle
import com.thorg.core.visitHistory.focusNoteForTestWithoutUnfocus
import com.thorg.core.visitHistory.impl.VisitationHistoryConfigImpl
import com.thorg.core.visitHistory.visitForTest
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.test.integsetup.kernelForTest.ConfigOverrides
import com.thorg.test.integsetup.kernelForTest.ThorgTestContext
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import kotlin.time.Duration.Companion.seconds

/**
 * Integration tests for vault de-registration with visit history.
 *
 * Specifically tests that deregistered vaults do NOT appear in [kernel.api.vault.getVaultsForDeregistration]
 * even when they have visit history (i.e., notes from that vault were recently visited).
 *
 * Also tests that deregistration properly clears pending focus events via
 * [VisitHistoryService.dropFocusIfInVault] to prevent UNFOCUS errors.
 */
@OptIn(ExperimentalKotest::class)
class VaultDeregistration_WithVisitHistory_IntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("GIVEN a vault with visit history").config(isIntegTestEnabled()) {

        describe("AND vault is visited then deregistered") {

          it("THEN getVaultsForDeregistration() does NOT contain the deregistered vault") {
            // GIVEN - register a new vault
            val vaultDir = kernel.workspace().directoryWorkspace.resolveDirectory("vault-with-visit-history-test")
            vaultDir.mkdirs()
            kernel.api.vault.register(vaultDir)
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            // Get the registered vault
            val registeredVault = kernel.workspace().getVaults().first { it.directory == vaultDir }

            // Create a note in the vault and visit it
            val note = kernel.createNewNote("visited_note", vault = registeredVault)
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            kernel.visitHistoryService.visitForTest(note)
            // Wait for visit persistence to complete before deregistration
            kernel.awaitUnfocusWriteCompletionAndKernelToSettle()
            // Give time for async operations to complete
            kernel.visitHistoryService.awaitUnfocusWriteCompletion()

            // Verify vault is in the deregistration list before deregistering
            val deregListBefore = kernel.api.vault.getVaultsForDeregistration()
            val wasInList = deregListBefore.any { it.directory == vaultDir }
            wasInList shouldBe true

            // WHEN - deregister the vault
            kernel.api.vault.deregister(vaultDir)
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            // THEN - vault should NOT be in deregistration list despite having visit history
            val deregListAfter = kernel.api.vault.getVaultsForDeregistration()
            val vaultDirectories = deregListAfter.map { it.directory }
            vaultDirectories shouldNotContain vaultDir
          }
        }

        describe("AND note is currently focused (no UNFOCUS sent)") {
          it("THEN deregistration succeeds without error and focus is cleared") {
            // GIVEN - register a new vault
            val vaultDir = kernel.workspace().directoryWorkspace.resolveDirectory("vault-focus-deregister-test")
            vaultDir.mkdirs()
            kernel.api.vault.register(vaultDir)
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            // Get the registered vault
            val registeredVault = kernel.workspace().getVaults().first { it.directory == vaultDir }

            // Create a note in the vault
            val note = kernel.createNewNote("focused_note_to_deregister", vault = registeredVault)
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            // Focus it WITHOUT sending UNFOCUS (leaves note in FOCUS state)
            kernel.visitHistoryService.focusNoteForTestWithoutUnfocus(note)

            // Verify it's focused
            val focusedNoteId = kernel.visitHistoryService.getNoteInFocus(5.seconds)
            focusedNoteId?.value shouldBe note.id

            // WHEN - deregister the vault (should NOT throw)
            kernel.api.vault.deregister(vaultDir)
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            // THEN - no exception was thrown, focus is cleared
            val focusedAfter = kernel.visitHistoryService.getNoteInFocus(1.seconds)
            focusedAfter shouldBe null

            // AND - note is de-indexed
            kernel.asserter.assertNoNoteName("focused_note_to_deregister")
          }
        }
      }
    },
    config = run {
      val thorgTestContext = ThorgTestContext(
        configOverrides =
          ConfigOverrides(
            visitationHistoryConfig =
              VisitationHistoryConfigImpl(
                minVisitationMillis = 0L,
                autoUnfocusTtlMillis = 180_000L,
              ),
          ),
      )
      ThorgKernelDescribeSpecConfig.forIntegTest(
        thorgTestContext = thorgTestContext,
      )
    },
  )
