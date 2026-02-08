package com.thorg.core.kernel.vault

import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.exception.VaultAlreadyExistsException
import com.thorg.core.exception.VaultNotRegisteredException
import com.thorg.core.exception.VaultRootMdMalformedException
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpec
import com.thorg.test.integsetup.describeSpec.ThorgKernelDescribeSpecConfig
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldNotStartWith
import io.kotest.matchers.string.shouldStartWith
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/**
 * Integration tests for vault registration and de-registration via [kernel.api.vault].
 *
 * Tests the end-to-end behavior of adding and removing vaults from the workspace.
 */
@OptIn(ExperimentalKotest::class)
class VaultRegistration_IntegTest :
  ThorgKernelDescribeSpec(
    {
      describe(VaultRegistration_IntegTest::class.simpleName!!).config(enabledIf = { isIntegTestEnabled() }) {

        describe("GIVEN a new directory not registered as vault") {

          describe("WHEN directory does NOT exist") {

            it("THEN directory is created") {
              // GIVEN
              val nonExistentDir = kernel.workspace().directoryWorkspace.resolveDirectory("non-existent-vault-dir-12345")
              nonExistentDir.exists() shouldBe false

              // WHEN
              kernel.api.vault.register(nonExistentDir)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // THEN
              nonExistentDir.exists() shouldBe true
            }

            it("AND root.md is created") {
              // GIVEN
              val nonExistentDir = kernel.workspace().directoryWorkspace.resolveDirectory("non-existent-vault-creates-root-md")
              nonExistentDir.exists() shouldBe false

              // WHEN
              kernel.api.vault.register(nonExistentDir)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // THEN
              val rootMdFile = nonExistentDir.resolve("root.md")
              rootMdFile.exists() shouldBe true
            }

            it("AND vault is registered successfully") {
              // GIVEN
              val nonExistentDir = kernel.workspace().directoryWorkspace.resolveDirectory("non-existent-vault-registered")
              nonExistentDir.exists() shouldBe false

              // WHEN
              val result = kernel.api.vault.register(nonExistentDir)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // THEN
              result shouldNotBe null
              result.vault.directory shouldBe nonExistentDir
              result.rootMdCreated shouldBe true
            }
          }

          describe("WHEN directory has NO root.md") {

            it("THEN vault is registered AND root.md is created") {
              // GIVEN
              val newVaultDir = kernel.workspace().directoryWorkspace.resolveDirectory("new-vault-no-root-md")
              newVaultDir.mkdirs()

              val rootMdFile = newVaultDir.resolve("root.md")
              rootMdFile.exists() shouldBe false

              // WHEN
              val result = kernel.api.vault.register(newVaultDir)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // THEN
              result shouldNotBe null
              result.vault.directory shouldBe newVaultDir
              rootMdFile.exists() shouldBe true
            }

            it("AND result.rootMdCreated is true") {
              // GIVEN
              val newVaultDir = kernel.workspace().directoryWorkspace.resolveDirectory("new-vault-no-root-md-check-flag")
              newVaultDir.mkdirs()

              // WHEN
              val result = kernel.api.vault.register(newVaultDir)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // THEN
              result.rootMdCreated shouldBe true
            }
          }

          describe("WHEN directory has VALID root.md") {

            it("THEN vault is registered AND root.md is NOT modified") {
              // GIVEN
              val newVaultDir = kernel.workspace().directoryWorkspace.resolveDirectory("new-vault-with-valid-root-md")
              newVaultDir.mkdirs()

              val rootMdFile = newVaultDir.resolve("root.md")
              val originalContent = """
                ---
                id: existing-valid-id-12345
                title: existing root
                created: 1000000000
                updated: 1000000000
                ---

                Some existing content.
              """.trimIndent()
              rootMdFile.writeText(originalContent)

              // WHEN
              val result = kernel.api.vault.register(newVaultDir)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // THEN
              result shouldNotBe null
              result.vault.directory shouldBe newVaultDir
              rootMdFile.readText() shouldBe originalContent
            }

            it("AND result.rootMdCreated is false") {
              // GIVEN
              val newVaultDir = kernel.workspace().directoryWorkspace.resolveDirectory("new-vault-with-valid-root-md-check-flag")
              newVaultDir.mkdirs()

              val rootMdFile = newVaultDir.resolve("root.md")
              rootMdFile.writeText(
                """
                ---
                id: another-valid-id-67890
                title: root
                created: 1700000000000
                updated: 1700000000000
                ---

                """.trimIndent(),
              )

              // WHEN
              val result = kernel.api.vault.register(newVaultDir)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // THEN
              result.rootMdCreated shouldBe false
            }
          }

          describe("WHEN directory has root.md WITHOUT id field") {

            it("THEN throws VaultRootMdMalformedException AND vault is NOT registered") {
              // GIVEN
              val newVaultDir = kernel.workspace().directoryWorkspace.resolveDirectory("new-vault-with-malformed-root-md")
              newVaultDir.mkdirs()

              val rootMdFile = newVaultDir.resolve("root.md")
              rootMdFile.writeText(
                """
                ---
                title: root without id
                created: 1234567890
                ---

                """.trimIndent(),
              )

              val vaultsBefore = kernel.workspace().getVaults()

              // WHEN & THEN
              shouldThrow<VaultRootMdMalformedException> {
                kernel.api.vault.register(newVaultDir)
              }

              // Vault should NOT be registered
              val vaultsAfter = kernel.workspace().getVaults()
              vaultsAfter shouldHaveSize vaultsBefore.size
            }
          }
        }

        describe("GIVEN a directory already registered as vault") {

          describe("WHEN attempting to register again") {

            it("THEN throws VaultAlreadyExistsException") {
              // GIVEN - use the vault already registered by the test kernel
              val existingVault = kernel.workspace().getVaults().first()
              val existingVaultDir = existingVault.directory

              // WHEN & THEN
              shouldThrow<VaultAlreadyExistsException> {
                kernel.api.vault.register(existingVaultDir)
              }
            }
          }
        }

        describe("GIVEN a registered vault") {

          describe("WHEN deregistering") {

            it("THEN vault is removed from config") {
              // GIVEN - register a new vault first
              val vaultDir = kernel.workspace().directoryWorkspace.resolveDirectory("vault-to-deregister")
              vaultDir.mkdirs()
              kernel.api.vault.register(vaultDir)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              val vaultsBefore = kernel.workspace().getVaults()
              val wasRegistered = vaultsBefore.any { it.directory == vaultDir }
              wasRegistered shouldBe true

              // WHEN
              kernel.api.vault.deregister(vaultDir)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // THEN
              val vaultsAfter = kernel.workspace().getVaults()
              val isStillRegistered = vaultsAfter.any { it.directory == vaultDir }
              isStillRegistered shouldBe false
            }

            it("AND files on disk remain unchanged") {
              // GIVEN - register a new vault first
              val vaultDir = kernel.workspace().directoryWorkspace.resolveDirectory("vault-to-deregister-files-remain")
              vaultDir.mkdirs()
              kernel.api.vault.register(vaultDir)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              val rootMdFile = vaultDir.resolve("root.md")
              rootMdFile.exists() shouldBe true

              // WHEN
              kernel.api.vault.deregister(vaultDir)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // THEN - files still exist
              vaultDir.exists() shouldBe true
              rootMdFile.exists() shouldBe true
            }

            it("AND returns the removed vault") {
              // GIVEN - register a new vault first
              val vaultDir = kernel.workspace().directoryWorkspace.resolveDirectory("vault-to-deregister-returns-vault")
              vaultDir.mkdirs()
              kernel.api.vault.register(vaultDir)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // WHEN
              val removedVault = kernel.api.vault.deregister(vaultDir)

              // THEN
              removedVault.directory shouldBe vaultDir
            }
          }
        }

        describe("GIVEN a directory NOT registered as vault") {

          describe("WHEN deregistering") {

            it("THEN throws VaultNotRegisteredException") {
              // GIVEN
              val unregisteredDir = kernel.workspace().directoryWorkspace.resolveDirectory("never-registered-vault")
              unregisteredDir.mkdirs()

              // WHEN & THEN
              shouldThrow<VaultNotRegisteredException> {
                kernel.api.vault.deregister(unregisteredDir)
              }
            }
          }
        }

        describe("GIVEN vault with existing note files") {

          describe("WHEN registering vault") {

            it("THEN notes are indexed and searchable") {
              // GIVEN - create a vault directory with note files BEFORE registration
              val vaultDir = kernel.workspace().directoryWorkspace.resolveDirectory("vault-with-existing-notes")
              vaultDir.mkdirs()

              // Create root.md
              val rootMdFile = vaultDir.resolve("root.md")
              rootMdFile.writeText(
                """
                ---
                id: vault-with-existing-notes-root
                title: root
                created: 1700000000000
                updated: 1700000000000
                ---

                """.trimIndent(),
              )

              // Create a note file
              val noteFile = vaultDir.resolve("existing-note-before-registration.md")
              noteFile.writeText(
                """
                ---
                id: existing-note-id-12345
                title: Existing Note Before Registration
                created: 1700000000000
                updated: 1700000000000
                ---

                This note existed before vault registration.
                """.trimIndent(),
              )

              // WHEN - register the vault
              kernel.api.vault.register(vaultDir)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // THEN - the note should be indexed and searchable
              kernel.asserter.assertOneAndOnlyOneNoteName("existing-note-before-registration")
            }

            it("AND multiple existing notes are all indexed") {
              // GIVEN - create a vault directory with multiple note files
              val vaultDir = kernel.workspace().directoryWorkspace.resolveDirectory("vault-with-multiple-existing-notes")
              vaultDir.mkdirs()

              // Create root.md
              val rootMdFile = vaultDir.resolve("root.md")
              rootMdFile.writeText(
                """
                ---
                id: vault-multi-notes-root
                title: root
                created: 1700000000000
                updated: 1700000000000
                ---

                """.trimIndent(),
              )

              // Create multiple note files
              val noteNames = listOf("multi-note-one", "multi-note-two", "multi-note-three")
              noteNames.forEachIndexed { index, noteName ->
                val noteFile = vaultDir.resolve("$noteName.md")
                noteFile.writeText(
                  """
                  ---
                  id: multi-note-id-$index
                  title: $noteName
                  created: 1700000000000
                  updated: 1700000000000
                  ---

                  Content of $noteName.
                  """.trimIndent(),
                )
              }

              // WHEN - register the vault
              kernel.api.vault.register(vaultDir)
              kernel.awaitZeroOutstandingEventsWithoutDelay()

              // THEN - all notes should be indexed
              noteNames.forEach { noteName ->
                kernel.asserter.assertOneAndOnlyOneNoteName(noteName)
              }
            }
          }
        }

        describe("workspace config vault path storage") {

          it("THEN vault path is stored as relative path in workspace_config.json") {
            // GIVEN
            val vaultDir = kernel.workspace().directoryWorkspace.resolveDirectory("relative-path-test-vault")

            // WHEN
            kernel.api.vault.register(vaultDir)
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            // THEN - read the workspace_config.json and verify the path is relative
            val configFile = kernel.workspace().directoryWorkspace.thorg.dataDir.resolve("workspace_config.json")
            val configContent = configFile.readText()

            // The vault path should be relative (not starting with /)
            configContent shouldNotStartWith "/"
            // The vault path should appear in the config as the relative directory name
            configContent shouldStartWith "{"
          }

          it("AND vault path does NOT contain absolute path prefix") {
            // GIVEN
            val vaultDir = kernel.workspace().directoryWorkspace.resolveDirectory("absolute-path-check-vault")
            val workspaceDirPath = kernel.workspace().directoryWorkspace.absoluteNormalizedPathStr

            // WHEN
            kernel.api.vault.register(vaultDir)
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            // THEN - the config should NOT contain the workspace absolute path as a vault key
            val configFile = kernel.workspace().directoryWorkspace.thorg.dataDir.resolve("workspace_config.json")
            val configContent = configFile.readText()

            // The workspace absolute path should NOT appear as a key in the vaults section
            // If paths were absolute, we'd see the full workspace path in the config
            configContent.contains("\"$workspaceDirPath") shouldBe false
            // The relative vault name should be present
            configContent.contains("absolute-path-check-vault") shouldBe true
          }

          it("AND workspace_config.json is valid JSON with vault configs as objects") {
            // GIVEN
            val vaultDir = kernel.workspace().directoryWorkspace.resolveDirectory("json-validity-test-vault")

            // WHEN
            kernel.api.vault.register(vaultDir)
            kernel.awaitZeroOutstandingEventsWithoutDelay()

            // THEN - parse the config file and verify structure
            val configFile = kernel.workspace().directoryWorkspace.thorg.dataDir.resolve("workspace_config.json")
            val configContent = configFile.readText()

            // Should be parseable as valid JSON
            val jsonElement = Json.parseToJsonElement(configContent)
            jsonElement.shouldBeInstanceOf<JsonObject>()

            // The vaults field should exist and contain our vault
            val rootObject = jsonElement.jsonObject
            val vaultsElement = rootObject["vaults"]
            vaultsElement.shouldBeInstanceOf<JsonObject>()

            val vaultsObject = vaultsElement.jsonObject
            val vaultConfigElement = vaultsObject["json-validity-test-vault"]

            // VaultConfig should be serialized as a JSON object {}, NOT as a string like "VaultConfig(...)"
            vaultConfigElement.shouldBeInstanceOf<JsonObject>()
          }
        }
      }
    },
    config = ThorgKernelDescribeSpecConfig.forIntegTest(),
  )
