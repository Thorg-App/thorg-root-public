package com.thorg.core.data.core.vault.impl

import com.asgard.core.out.impl.NoOpOutFactory
import com.asgard.core.serialization.yaml.yamlMapper
import com.asgard.core.testTools.tmpNewDirInKotlinOutDir
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.config.workspaceJsonConfig.VaultConfig
import com.thorg.core.data.config.workspaceJsonConfig.WorkspaceConfigData
import com.thorg.core.data.config.workspaceJsonConfig.WorkspaceConfigJson
import com.thorg.core.data.config.workspaceJsonConfig.dendronMigrator.DendronMigrator
import com.thorg.core.data.config.workspaceJsonConfig.dendronMigrator.MigrateParams
import com.thorg.core.data.core.vault.VaultConfigSnapshot
import com.thorg.core.data.core.vault.VaultConfigStore
import com.thorg.core.data.core.vault.VaultRegistry
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot

/**
 * Tests for [VaultInitializer].
 *
 * Verifies the priority-based vault configuration loading:
 * 1. workspace_config.json (if exists)
 * 2. dendron.yml (migrate, then use workspace_config.json)
 * 3. Child directories fallback
 */
class VaultInitializerTest : AsgardDescribeSpec({

  describe("VaultInitializer") {

    describe("GIVEN workspace_config.json exists") {

      it("THEN uses workspace_config.json directly") {
        // GIVEN
        val tempWorkspace = createTempWorkspaceDirectory()
        val vaultPaths = listOf("notes", "projects/work")

        // Create workspace_config.json
        val configJson = WorkspaceConfigJson(tempWorkspace.thorg.dataDir.resolve("workspace_config.json").path)
        val vaults = vaultPaths.associateWith { VaultConfig() }
        configJson.write(WorkspaceConfigData(vaults = vaults))

        // Create the vault directories
        vaultPaths.forEach { path ->
          tempWorkspace.resolveDirectory(path).mkdirs()
        }

        val testObjects = createTestObjects(tempWorkspace)
        val initializer = testObjects.initializer

        // WHEN
        val result = initializer.initialize()

        // THEN
        result.map { it.directory.name } shouldContainExactlyInAnyOrder listOf("notes", "work")
        coVerify(exactly = 0) { testObjects.dendronMigrator.migrate(any()) }
      }

      it("THEN does NOT migrate even if dendron.yml also exists") {
        // GIVEN
        val tempWorkspace = createTempWorkspaceDirectory()
        val vaultPaths = listOf("vault1")

        // Create workspace_config.json
        val configJson = WorkspaceConfigJson(tempWorkspace.thorg.dataDir.resolve("workspace_config.json").path)
        val vaults = vaultPaths.associateWith { VaultConfig() }
        configJson.write(WorkspaceConfigData(vaults = vaults))

        // Also create dendron.yml (should be ignored)
        tempWorkspace.resolve("dendron.yml").writeText("""
          workspace:
            vaults:
              - fsPath: different_vault
        """.trimIndent())

        // Create the vault directory
        tempWorkspace.resolveDirectory("vault1").mkdirs()

        val testObjects = createTestObjects(tempWorkspace)
        val initializer = testObjects.initializer

        // WHEN
        val result = initializer.initialize()

        // THEN - should use workspace_config.json, NOT dendron.yml
        result.size shouldBe 1
        result[0].directory.name shouldBe "vault1"
        coVerify(exactly = 0) { testObjects.dendronMigrator.migrate(any()) }
      }
    }

    describe("GIVEN only dendron.yml exists (no workspace_config.json)") {

      it("THEN migrates dendron.yml to workspace_config.json") {
        // GIVEN
        val tempWorkspace = createTempWorkspaceDirectory()

        // Create dendron.yml
        tempWorkspace.resolve("dendron.yml").writeText("""
          workspace:
            vaults:
              - fsPath: notes
        """.trimIndent())

        // Create the vault directory
        tempWorkspace.resolveDirectory("notes").mkdirs()

        val testObjects = createTestObjects(tempWorkspace, simulateMigration = true)

        // WHEN
        val result = testObjects.initializer.initialize()

        // THEN
        coVerify(exactly = 1) { testObjects.dendronMigrator.migrate(any()) }
        result.size shouldBe 1
        result[0].directory.name shouldBe "notes"
      }

      it("THEN returns vaults from newly created workspace_config.json") {
        // GIVEN
        val tempWorkspace = createTempWorkspaceDirectory()

        // Create dendron.yml with multiple vaults
        tempWorkspace.resolve("dendron.yml").writeText("""
          workspace:
            vaults:
              - fsPath: vault1
              - fsPath: vault2
        """.trimIndent())

        // Create the vault directories
        tempWorkspace.resolveDirectory("vault1").mkdirs()
        tempWorkspace.resolveDirectory("vault2").mkdirs()

        val testObjects = createTestObjects(
          tempWorkspace,
          simulateMigration = true,
          migratedVaults = mapOf("vault1" to VaultConfig(), "vault2" to VaultConfig()),
        )

        // WHEN
        val result = testObjects.initializer.initialize()

        // THEN
        result.map { it.directory.name } shouldContainExactlyInAnyOrder listOf("vault1", "vault2")
      }
    }

    describe("GIVEN neither workspace_config.json nor dendron.yml exists") {

      it("THEN falls back to reading workspace child directories") {
        // GIVEN
        val tempWorkspace = createTempWorkspaceDirectory()

        // Create some directories (no config files)
        tempWorkspace.resolveDirectory("notes").mkdirs()
        tempWorkspace.resolveDirectory("projects").mkdirs()

        val testObjects = createTestObjects(tempWorkspace)

        // WHEN
        val result = testObjects.initializer.initialize()

        // THEN
        result.map { it.directory.name } shouldContainExactlyInAnyOrder listOf("notes", "projects")
        coVerify(exactly = 0) { testObjects.dendronMigrator.migrate(any()) }
      }

      it("THEN excludes hidden directories from fallback") {
        // GIVEN
        val tempWorkspace = createTempWorkspaceDirectory()

        // Create visible and hidden directories
        tempWorkspace.resolveDirectory("notes").mkdirs()
        tempWorkspace.resolveDirectory(".hidden").mkdirs()

        val testObjects = createTestObjects(tempWorkspace)

        // WHEN
        val result = testObjects.initializer.initialize()

        // THEN - should only include visible directories
        result.size shouldBe 1
        result[0].directory.name shouldBe "notes"
      }

      it("THEN persists discovered vaults to workspace_config.json") {
        // GIVEN
        val tempWorkspace = createTempWorkspaceDirectory()

        // Create some directories
        tempWorkspace.resolveDirectory("notes").mkdirs()

        val testObjects = createTestObjects(tempWorkspace)

        // WHEN
        testObjects.initializer.initialize()

        // THEN - workspace_config.json should be created
        val configJson = WorkspaceConfigJson(tempWorkspace.thorg.dataDir.resolve("workspace_config.json").path)
        val savedConfig = configJson.read()
        savedConfig.vaults.keys shouldContainExactlyInAnyOrder listOf("notes")
      }
    }
  }
})

/**
 * Creates a temporary workspace directory with .thorg/data already created.
 */
private suspend fun createTempWorkspaceDirectory(): DirectoryWorkspace {
  val baseDir = tmpNewDirInKotlinOutDir("VaultInitializerTest")
  return DirectoryWorkspace.standard(baseDir)
}

private data class TestObjects(
  val vaultRegistry: VaultRegistry,
  val vaultConfigStore: VaultConfigStore,
  val dendronMigrator: DendronMigrator,
  val initializer: VaultInitializer,
)

/**
 * Creates test objects for VaultInitializer testing.
 *
 * @param workspaceDir The workspace directory
 * @param simulateMigration If true, configures the mock migrator to actually write the config
 * @param migratedVaults Vaults to use when simulating migration (defaults to single "notes" vault)
 */
private fun createTestObjects(
  workspaceDir: DirectoryWorkspace,
  simulateMigration: Boolean = false,
  migratedVaults: Map<String, VaultConfig> = mapOf("notes" to VaultConfig()),
): TestObjects {
  val outFactory = NoOpOutFactory()
  val vaultFactory = VaultFactoryImpl(outFactory)
  val vaultRegistry = VaultRegistryImpl()
  val workspaceConfigFile = workspaceDir.thorg.dataDir.resolve("workspace_config.json")
  val workspaceConfigJson = WorkspaceConfigJson(workspaceConfigFile.path)
  val vaultConfigStore = VaultConfigStoreImpl(
    workspaceConfigJson,
    configFileExists = { workspaceConfigFile.exists() },
  )

  val paramsSlot = slot<MigrateParams>()
  val mockDendronMigrator = mockk<DendronMigrator> {
    if (simulateMigration) {
      coEvery { migrate(capture(paramsSlot)) } coAnswers {
        // Simulate migration by writing the workspace_config.json
        val params = paramsSlot.captured
        params.workspaceDirectory.thorg.dataDir.mkdirs()
        params.workspaceConfigJson.write(
          WorkspaceConfigData(vaults = migratedVaults)
        )
      }
    }
  }

  val initializer = VaultInitializer(
    workspaceDir = workspaceDir,
    vaultRegistry = vaultRegistry,
    vaultConfigStore = vaultConfigStore,
    vaultFactory = vaultFactory,
    outFactory = outFactory,
    yamlMapper = yamlMapper(),
    dendronMigrator = mockDendronMigrator,
    workspaceConfigJson = workspaceConfigJson,
  )

  return TestObjects(
    vaultRegistry = vaultRegistry,
    vaultConfigStore = vaultConfigStore,
    dendronMigrator = mockDendronMigrator,
    initializer = initializer,
  )
}
