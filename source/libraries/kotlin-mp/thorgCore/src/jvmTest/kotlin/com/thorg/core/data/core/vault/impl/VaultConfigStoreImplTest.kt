package com.thorg.core.data.core.vault.impl

import com.asgard.core.testTools.tmpNewDirInKotlinOutDir
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.config.workspaceJsonConfig.WorkspaceConfigJson
import com.thorg.core.data.core.vault.VaultConfigSnapshot
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe

/**
 * Tests for [VaultConfigStoreImpl].
 *
 * Verifies persistence layer for vault configuration.
 */
class VaultConfigStoreImplTest : AsgardDescribeSpec({

  describe("VaultConfigStore") {

    describe("read") {

      it("GIVEN config file does not exist WHEN read THEN returns null") {
        // GIVEN
        val (store, _) = createTestConfigStore(fileExists = false)

        // WHEN
        val result = store.read()

        // THEN
        result shouldBe null
      }

      it("GIVEN config file exists with vaults WHEN read THEN returns snapshot") {
        // GIVEN
        // Start with fileExists=false so first write doesn't try to read non-existent file
        val (store, configJson) = createTestConfigStore(fileExists = false)
        val vaults = setOf("vault1", "vault2")

        // Write initial config (creates the file)
        store.write(VaultConfigSnapshot(vaults))

        // WHEN - now the file actually exists
        val result = store.read()

        // THEN
        result shouldBe VaultConfigSnapshot(vaults)
        result?.vaultRelativePaths shouldContainExactlyInAnyOrder vaults.toList()
      }
    }

    describe("write") {

      it("GIVEN new config WHEN write THEN persists to file") {
        // GIVEN
        val (store, configJson) = createTestConfigStore(fileExists = false)
        val snapshot = VaultConfigSnapshot(setOf("notes", "projects"))

        // WHEN
        store.write(snapshot)

        // THEN
        val data = configJson.read()
        data.vaults.keys shouldContainExactlyInAnyOrder listOf("notes", "projects")
      }

      it("GIVEN existing config WHEN write new config THEN overwrites") {
        // GIVEN
        val (store, configJson) = createTestConfigStore(fileExists = false)
        store.write(VaultConfigSnapshot(setOf("old-vault")))

        // WHEN
        store.write(VaultConfigSnapshot(setOf("new-vault")))

        // THEN
        val data = configJson.read()
        data.vaults.keys shouldContainExactlyInAnyOrder listOf("new-vault")
      }

      it("GIVEN empty config WHEN write THEN creates file with empty vaults") {
        // GIVEN
        val (store, configJson) = createTestConfigStore(fileExists = false)

        // WHEN
        store.write(VaultConfigSnapshot(emptySet()))

        // THEN
        val data = configJson.read()
        data.vaults.keys shouldBe emptySet<String>()
      }
    }

    describe("round-trip") {

      it("WHEN write then read THEN returns same data") {
        // GIVEN
        val (store, _) = createTestConfigStore(fileExists = false)
        val original = VaultConfigSnapshot(setOf("vault1", "vault2/nested"))

        // WHEN
        store.write(original)
        val result = store.read()

        // THEN
        result shouldBe original
      }
    }
  }
})

private data class TestConfigStore(
  val store: VaultConfigStoreImpl,
  val configJson: WorkspaceConfigJson,
)

private suspend fun createTestConfigStore(fileExists: Boolean): TestConfigStore {
  val baseDir = tmpNewDirInKotlinOutDir("VaultConfigStoreImplTest")
  baseDir.mkdirs()
  val configFile = baseDir.resolve("workspace_config.json")
  val configJson = WorkspaceConfigJson(configFile.path)

  val store = VaultConfigStoreImpl(
    workspaceConfigJson = configJson,
    configFileExists = { fileExists || configFile.exists() },
  )

  return TestConfigStore(store, configJson)
}
