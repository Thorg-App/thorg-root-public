package com.thorg.core.index.searchIndex.impl.focusedTests

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.core.Vault
import com.thorg.core.data.request.SimpleSearchRequestUI
import com.thorg.core.kernel.search
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import com.thorg.testsetup.kernelForTest.testNote.TestNote
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

/**
 * Integration test for vault name search functionality.
 *
 * Tests that vault names are indexed and searchable, with proper ranking.
 * Uses a workspace with 2 vaults: "vault-1" and "vault-2" (from default kernel)
 */
@OptIn(ExperimentalKotest::class)
class VaultNameSearchIntegTest :
  ThorgKernelDescribeSpec(
    {
      describe("Vault name search with 2 vaults").config(enabledIf = { isIntegTestEnabled() }) {

        describe("GIVEN identical notes in two different vaults") {
          val workspace = kernel.workspace()

          // Verify we have our expected 2 vaults (provided by default kernel)
          workspace.getVaults().size shouldBe 2

          val vault1 = workspace.getVaults()[0]
          val vault2 = workspace.getVaults()[1]

          // Vault names from default kernel: "vault-1" and "vault-2"
          vault1.name shouldBe "vault-1"
          vault2.name shouldBe "vault-2"

          // Helper to create same note in different vaults
          suspend fun createNoteInVault(
            vault: Vault,
            noteName: String,
            content: String,
          ): TestNote =
            kernel.testNoteFactory.createTestNote(
              name = noteName,
              markdownRawContent = content,
              vault = vault,
            )

          // Content WITHOUT numbers - numbers will come from vault names only
          val commonContent = "Learn programming language features and best practices."

          val noteInVault1 =
            createNoteInVault(
              vault = vault1,
              noteName = "test.guide",
              content = commonContent,
            )

          val noteInVault2 =
            createNoteInVault(
              vault = vault2,
              noteName = "test.guide",
              content = commonContent,
            )

          kernel.awaitZeroOutstandingEventsWithoutDelay()

          it("WHEN searching '1' THEN vault-1 note ranks higher than vault-2 note") {
            // Search for just the number from vault name
            // Only vault-1 has "1" in its vault name ("vault-1")
            val results = kernel.search(SimpleSearchRequestUI("1"))

            // Both notes should be found since they match on other criteria or at least vault-1 should be found
            val vault1NoteResult = results.noteBundle.searchResults.find { it.note.id == noteInVault1.note.id }
            val vault2NoteResult = results.noteBundle.searchResults.find { it.note.id == noteInVault2.note.id }

            vault1NoteResult shouldNotBe null

            // If vault-2 note is also found, vault-1 should rank higher
            if (vault2NoteResult != null) {
              val vault1Index = results.noteBundle.searchResults.indexOf(vault1NoteResult)
              val vault2Index = results.noteBundle.searchResults.indexOf(vault2NoteResult)
              vault1Index shouldBeLessThan vault2Index
            }
          }

          it("WHEN searching '2' THEN vault-2 note ranks higher than vault-1 note") {
            // Search for just the number from vault name
            // Only vault-2 has "2" in its vault name ("vault-2")
            val results = kernel.search(SimpleSearchRequestUI("2"))

            // Both notes should be found since they match on other criteria or at least vault-2 should be found
            val vault1NoteResult = results.noteBundle.searchResults.find { it.note.id == noteInVault1.note.id }
            val vault2NoteResult = results.noteBundle.searchResults.find { it.note.id == noteInVault2.note.id }

            vault2NoteResult shouldNotBe null

            // If vault-1 note is also found, vault-2 should rank higher
            if (vault1NoteResult != null) {
              val vault1Index = results.noteBundle.searchResults.indexOf(vault1NoteResult)
              val vault2Index = results.noteBundle.searchResults.indexOf(vault2NoteResult)
              vault2Index shouldBeLessThan vault1Index
            }
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTest(),
  )
