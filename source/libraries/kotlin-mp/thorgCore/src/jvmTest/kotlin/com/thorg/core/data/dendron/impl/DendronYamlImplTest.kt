package com.thorg.core.data.dendron.impl

import com.asgard.core.file.Directory
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.asgard.testTools.isIntegTestEnabled
import com.thorg.core.data.core.vault.VaultManager
import com.thorg.core.data.core.vault.impl.VaultConfigStoreImpl
import com.thorg.core.data.core.vault.impl.VaultFactoryImpl
import com.thorg.core.data.core.vault.impl.VaultManagerImpl
import com.thorg.core.data.core.vault.impl.VaultRegistryImpl
import com.thorg.core.data.config.workspaceJsonConfig.WorkspaceConfigJson
import com.thorg.core.data.dendron.DendronYaml
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import com.thorg.core.testutil.TF
import com.thorg.testsetup.CommonTF
import io.kotest.common.ExperimentalKotest
import io.kotest.matchers.shouldBe

/**
 * Tests for [DendronYamlImpl] covering various Dendron vault configuration scenarios.
 *
 * Reference: Dendron vault setup guide (.tmp/dendron-vault-setup-guide.md)
 *
 * Vault configuration scenarios covered:
 * - Single regular vault
 * - Multiple regular vaults (multi-vault setup)
 * - Mixed vaults: regular + self-contained
 * - Self-contained vault paths (with /notes subdirectory)
 */
@OptIn(ExperimentalKotest::class)
class DendronYamlImplTest :
  AsgardDescribeSpec({

    describe("GIVEN single regular vault (commit 1532e79)").config(enabledIf = { isIntegTestEnabled() }) {
      val (repoDir, dendronYaml) = parseUsingGitDrivenTesterCommit("1532e79")

      it("SHOULD return exactly one vault") {
        val statedVaults = dendronYaml.getStatedVaults()

        statedVaults.size shouldBe 1
      }

      it("SHOULD have vault name derived from directory name") {
        val statedVaults = dendronYaml.getStatedVaults()

        statedVaults[0].name shouldBe "vault1"
      }

      it("SHOULD resolve vault path relative to dendron.yml location") {
        val statedVaults = dendronYaml.getStatedVaults()

        statedVaults[0].directory shouldBe repoDir.resolveDirectory("vault1")
      }
    }

    describe("GIVEN two regular vaults (commit f5987b7)").config(enabledIf = { isIntegTestEnabled() }) {
      val (repoDir, dendronYaml) = parseUsingGitDrivenTesterCommit("f5987b7")

      it("SHOULD return both vaults") {
        val statedVaults = dendronYaml.getStatedVaults()

        statedVaults.size shouldBe 2
      }

      it("SHOULD have vault names derived from directory names") {
        val statedVaults = dendronYaml.getStatedVaults()

        statedVaults[0].name shouldBe "vault1"
        statedVaults[1].name shouldBe "vault2"
      }

      it("SHOULD preserve vault order from dendron.yml") {
        val statedVaults = dendronYaml.getStatedVaults()

        statedVaults[0].directory shouldBe repoDir.resolveDirectory("vault1")
        statedVaults[1].directory shouldBe repoDir.resolveDirectory("vault2")
      }
    }

    describe("GIVEN mixed vaults: regular + self-contained (commit 33d4a09)").config(enabledIf = { isIntegTestEnabled() }) {
      val (repoDir, dendronYaml) = parseUsingGitDrivenTesterCommit("33d4a09")

      it("SHOULD return both vaults") {
        val statedVaults = dendronYaml.getStatedVaults()

        statedVaults.size shouldBe 2
      }

      it("SHOULD have regular vault name from directory") {
        val statedVaults = dendronYaml.getStatedVaults()

        statedVaults[0].name shouldBe "simpleVault1"
      }

      it("SHOULD have self-contained vault name from notes subdirectory") {
        val statedVaults = dendronYaml.getStatedVaults()

        // Self-contained vaults have notes in 'notes' subdirectory
        // Vault name is derived from the actual notes directory
        statedVaults[1].name shouldBe "notes"
      }

      it("SHOULD resolve regular vault path directly") {
        val statedVaults = dendronYaml.getStatedVaults()

        statedVaults[0].directory shouldBe repoDir.resolveDirectory("simpleVault1")
      }

      it("SHOULD resolve self-contained vault path to notes subdirectory") {
        val statedVaults = dendronYaml.getStatedVaults()

        // selfContained: true vaults store notes in 'notes' subdirectory
        statedVaults[1].directory shouldBe
          repoDir.resolveDirectory("dependencies/localhost/selfContainedVault1/notes")
      }
    }

    describe("GIVEN vault idempotency across multiple calls").config(enabledIf = { isIntegTestEnabled() }) {
      it("SHOULD return same vault instances on repeated calls") {
        val (_, dendronYaml) = parseUsingGitDrivenTesterCommit("33d4a09")

        val firstCall = dendronYaml.getStatedVaults()
        val secondCall = dendronYaml.getStatedVaults()

        // VaultManager ensures single vault instance per directory
        firstCall[0] shouldBe secondCall[0]
        firstCall[1] shouldBe secondCall[1]
      }
    }
  })

/**
 * Creates a [DendronYaml] instance from a specific commit in the test data repository.
 *
 * Uses fresh [VaultManager] for each call to ensure test isolation.
 */
private suspend fun parseUsingGitDrivenTesterCommit(commitRevString: String): Pair<Directory, DendronYaml> {
  val gitDrivenTester = TF.gitDrivenTester("DendronYamlImplTest")
  gitDrivenTester.setStateToCommit(commitRevString)

  val repoDir = gitDrivenTester.repoDirectory()
  val workspaceDir = DirectoryWorkspace.standard(repoDir.path)

  // Create fresh VaultManager for test isolation
  val vaultManager = createVaultManagerForTest(workspaceDir)
  val dendronYaml =
    dendronYaml(
      vaultManager,
      CommonTF.yamlMapper.fromYamlFile(
        repoDir.resolve("dendron.yml"),
      ),
      TF.outFactory,
    )
  return Pair(repoDir, dendronYaml)
}

/**
 * Creates a VaultManager instance for testing.
 *
 * This VaultManager uses in-memory config store that doesn't persist to disk,
 * suitable for isolated testing.
 */
private fun createVaultManagerForTest(workspaceDir: DirectoryWorkspace): VaultManager {
  val vaultFactory = VaultFactoryImpl(TF.outFactory)
  val vaultRegistry = VaultRegistryImpl()
  val workspaceConfigFile = workspaceDir.thorg.dataDir.resolve("workspace_config.json")
  val workspaceConfigJson = WorkspaceConfigJson(workspaceConfigFile.path)
  val vaultConfigStore = VaultConfigStoreImpl(
    workspaceConfigJson,
    configFileExists = { workspaceConfigFile.exists() },
  )

  return VaultManagerImpl(
    vaultRegistry = vaultRegistry,
    vaultConfigStore = vaultConfigStore,
    vaultFactory = vaultFactory,
    workspaceDir = workspaceDir,
    outFactory = TF.outFactory,
  )
}
