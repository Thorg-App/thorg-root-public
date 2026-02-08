package com.thorg.core.kernel.vault

import com.asgard.core.annotation.AnchorPoint
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.exception.VaultNotRegisteredException
import com.thorg.core.testExtensions.createNewNote
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

/**
 * Tests for [thorg.workspace.vault.deregister](thorg://notes/1b22fik4xbcs7dpuo12n906)
 *
 * Integration tests for vault de-registration via [kernel.api.vault.deregister].
 *
 * Tests the end-to-end behavior of removing vaults from the workspace,
 * including verification that config files are updated and vault lists are refreshed.
 */
@AnchorPoint("anchor_point.pSOUiH9GC2I6E2Po5PGSW28K.E")
@OptIn(ExperimentalKotest::class)
class VaultDeregistration_IntegTest :
  ThorgKernelDescribeSpec(
    {
      describe(VaultDeregistration_IntegTest::class.simpleName!!).config(enabledIf = { isIntegTestEnabled() }) {

        describe("GIVEN vault is NOT registered") {

          describe("AND deregister attempt") {

            it("THEN throws VaultNotRegisteredException") {
              // GIVEN
              val unregisteredDir = kernel.workspace().directoryWorkspace.resolveDirectory("not-registered-vault-dir")
              unregisteredDir.mkdirs()

              // Verify it's not registered
              val isRegistered = kernel.workspace().getVaults().any { it.directory == unregisteredDir }
              isRegistered shouldBe false

              // WHEN & THEN
              shouldThrow<VaultNotRegisteredException> {
                kernel.api.vault.deregister(unregisteredDir)
              }
            }
          }
        }

        describe("GIVEN vault WAS registered") {

          describe("AND we deregister it") {

            it("THEN WorkspaceConfigJson is updated (vault removed from config file)") {
              // GIVEN - register a vault first
              val vaultDir = kernel.workspace().directoryWorkspace.resolveDirectory("vault-for-config-update-test")
              vaultDir.mkdirs()
              kernel.api.vault.register(vaultDir)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // Verify vault is in config file
              val configFile = kernel.workspace().directoryWorkspace.thorg.dataDir.resolve("workspace_config.json")
              val configContentBefore = configFile.readText()
              configContentBefore.contains("vault-for-config-update-test") shouldBe true

              // WHEN
              kernel.api.vault.deregister(vaultDir)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // THEN - vault is removed from config file
              val configContentAfter = configFile.readText()
              val jsonAfter = Json.parseToJsonElement(configContentAfter).jsonObject
              val vaultsObject = jsonAfter["vaults"]?.jsonObject

              // The vault should not be in the vaults map
              vaultsObject?.containsKey("vault-for-config-update-test") shouldBe false
            }

            it("THEN getVaultsForDeregistration() does NOT contain it anymore") {
              // GIVEN - register a vault first
              val vaultDir = kernel.workspace().directoryWorkspace.resolveDirectory("vault-for-deregistration-list-test")
              vaultDir.mkdirs()
              kernel.api.vault.register(vaultDir)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // Verify vault is in the deregistration list
              val deregListBefore = kernel.api.vault.getVaultsForDeregistration()
              val wasInList = deregListBefore.any { it.directory == vaultDir }
              wasInList shouldBe true

              // WHEN
              kernel.api.vault.deregister(vaultDir)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // THEN - vault is no longer in deregistration list
              val deregListAfter = kernel.api.vault.getVaultsForDeregistration()
              val vaultDirectories = deregListAfter.map { it.directory }
              vaultDirectories shouldNotContain vaultDir
            }

            it("THEN kernel.workspace().getVaults() does NOT contain it anymore") {
              // GIVEN - register a vault first
              val vaultDir = kernel.workspace().directoryWorkspace.resolveDirectory("vault-for-getvaults-list-test")
              vaultDir.mkdirs()
              kernel.api.vault.register(vaultDir)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // Verify vault is in the vaults list
              val vaultsBefore = kernel.workspace().getVaults()
              val wasInList = vaultsBefore.any { it.directory == vaultDir }
              wasInList shouldBe true

              // WHEN
              kernel.api.vault.deregister(vaultDir)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // THEN - vault is no longer in vaults list
              val vaultsAfter = kernel.workspace().getVaults()
              val vaultDirectories = vaultsAfter.map { it.directory }
              vaultDirectories shouldNotContain vaultDir
            }
          }
        }

        describe("GIVEN vault with indexed notes") {

          describe("WHEN deregistering vault") {

            it("THEN notes are de-indexed and NOT searchable") {
              // GIVEN - register a vault with notes
              val vaultDir = kernel.workspace().directoryWorkspace.resolveDirectory("vault-for-deindex-test")
              vaultDir.mkdirs()

              // Create root.md
              val rootMdFile = vaultDir.resolve("root.md")
              rootMdFile.writeText(
                """
                ---
                id: vault-for-deindex-root
                title: root
                created: 1700000000000
                updated: 1700000000000
                ---

                """.trimIndent(),
              )

              // Create a note file
              val noteFile = vaultDir.resolve("note-to-be-deindexed.md")
              noteFile.writeText(
                """
                ---
                id: note-to-deindex-id
                title: Note To Be DeIndexed
                created: 1700000000000
                updated: 1700000000000
                ---

                This note will be de-indexed when vault is deregistered.
                """.trimIndent(),
              )

              // Register and wait for indexing
              kernel.api.vault.register(vaultDir)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // Verify note is indexed
              kernel.asserter.assertOneAndOnlyOneNoteName("note-to-be-deindexed")

              // WHEN - deregister the vault
              kernel.api.vault.deregister(vaultDir)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // THEN - note should no longer be in index
              kernel.asserter.assertNoNoteName("note-to-be-deindexed")
            }

            it("AND multiple notes are all de-indexed") {
              // GIVEN - register a vault with multiple notes
              val vaultDir = kernel.workspace().directoryWorkspace.resolveDirectory("vault-multi-deindex-test")
              vaultDir.mkdirs()

              // Create root.md
              val rootMdFile = vaultDir.resolve("root.md")
              rootMdFile.writeText(
                """
                ---
                id: vault-multi-deindex-root
                title: root
                created: 1700000000000
                updated: 1700000000000
                ---

                """.trimIndent(),
              )

              // Create multiple note files
              val noteNames = listOf("deindex-note-one", "deindex-note-two", "deindex-note-three")
              noteNames.forEachIndexed { index, noteName ->
                val noteFile = vaultDir.resolve("$noteName.md")
                noteFile.writeText(
                  """
                  ---
                  id: deindex-multi-note-id-$index
                  title: $noteName
                  created: 1700000000000
                  updated: 1700000000000
                  ---

                  Content of $noteName.
                  """.trimIndent(),
                )
              }

              // Register and wait for indexing
              kernel.api.vault.register(vaultDir)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // Verify all notes are indexed
              noteNames.forEach { noteName ->
                kernel.asserter.assertOneAndOnlyOneNoteName(noteName)
              }

              // WHEN - deregister the vault
              kernel.api.vault.deregister(vaultDir)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // THEN - all notes should be de-indexed
              noteNames.forEach { noteName ->
                kernel.asserter.assertNoNoteName(noteName)
              }
            }

            it("AND notes in other vaults remain indexed") {
              // GIVEN - register a vault with notes
              val vaultDir = kernel.workspace().directoryWorkspace.resolveDirectory("vault-deindex-isolation-test")
              vaultDir.mkdirs()

              // Create root.md
              val rootMdFile = vaultDir.resolve("root.md")
              rootMdFile.writeText(
                """
                ---
                id: vault-deindex-isolation-root
                title: root
                created: 1700000000000
                updated: 1700000000000
                ---

                """.trimIndent(),
              )

              // Create a note file in new vault
              val noteFile = vaultDir.resolve("note-in-deregistered-vault.md")
              noteFile.writeText(
                """
                ---
                id: isolation-test-note-id
                title: Note In Deregistered Vault
                created: 1700000000000
                updated: 1700000000000
                ---

                This note is in the vault that will be deregistered.
                """.trimIndent(),
              )

              // Register new vault
              kernel.api.vault.register(vaultDir)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // Verify note is indexed
              kernel.asserter.assertOneAndOnlyOneNoteName("note-in-deregistered-vault")

              // Get a note from the original vault (created by kernel test setup)
              val originalVault = kernel.workspace().getVaults().find { it.directory != vaultDir }!!
              val originalVaultNoteName = "isolation-original-vault-note"
              kernel.createNewNote(originalVaultNoteName, vault = originalVault)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              kernel.asserter.assertOneAndOnlyOneNoteName(originalVaultNoteName)

              // WHEN - deregister the new vault
              kernel.api.vault.deregister(vaultDir)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // THEN - new vault note should be de-indexed
              kernel.asserter.assertNoNoteName("note-in-deregistered-vault")

              // AND - original vault note should still be indexed
              kernel.asserter.assertOneAndOnlyOneNoteName(originalVaultNoteName)
            }
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTest(),
  )
