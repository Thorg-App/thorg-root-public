package com.thorg.core.data.config.workspaceJsonConfig.dendronMigrator

import com.asgard.core.file.directory
import com.asgard.core.file.impl.filePath
import com.asgard.core.out.impl.NoOpOutFactory
import com.asgard.core.testTools.tmpNewDirInKotlinOutDir
import com.asgard.testTools.describe_spec.AsgardDescribeSpec
import com.thorg.core.data.config.workspaceJsonConfig.WorkspaceConfigJson
import com.thorg.core.data.environment.directories.DirectoryWorkspace
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk

/**
 * Tests for [DendronMigratorImpl].
 *
 * Uses mock [DendronVaultConfigReader] to isolate migrator logic from YAML parsing.
 */
class DendronMigratorImplTest : AsgardDescribeSpec({

  describe("DendronMigratorImpl") {

    describe("GIVEN mock reader returns vaults") {

      it("THEN writes all vaults to workspace_config.json") {
        // GIVEN
        val mockReader = mockk<DendronVaultConfigReader> {
          coEvery { readVaultEntries() } returns listOf(
            DendronVaultEntry("notes"),
            DendronVaultEntry("projects/work"),
          )
        }
        val tempDir = createTempWorkspaceDirectory()
        val configJson = WorkspaceConfigJson(tempDir.thorg.dataDir.resolve("workspace_config.json").path)
        val migrator = DendronMigratorImpl(NoOpOutFactory())

        // WHEN
        migrator.migrate(MigrateParams(tempDir, mockReader, configJson))

        // THEN
        val result = configJson.read()
        result.vaults.keys shouldContainExactlyInAnyOrder listOf("notes", "projects/work")
      }

      it("THEN creates empty vaults map for empty vault list") {
        // GIVEN
        val mockReader = mockk<DendronVaultConfigReader> {
          coEvery { readVaultEntries() } returns emptyList()
        }
        val tempDir = createTempWorkspaceDirectory()
        val configJson = WorkspaceConfigJson(tempDir.thorg.dataDir.resolve("workspace_config.json").path)
        val migrator = DendronMigratorImpl(NoOpOutFactory())

        // WHEN
        migrator.migrate(MigrateParams(tempDir, mockReader, configJson))

        // THEN
        val result = configJson.read()
        result.vaults shouldBe emptyMap()
      }

      it("THEN ensures directory exists by calling mkdirs (idempotent)") {
        // GIVEN
        val mockReader = mockk<DendronVaultConfigReader> {
          coEvery { readVaultEntries() } returns listOf(DendronVaultEntry("notes"))
        }
        val tempDir = createTempWorkspaceDirectory()
        val configJson = WorkspaceConfigJson(tempDir.thorg.dataDir.resolve("workspace_config.json").path)
        val migrator = DendronMigratorImpl(NoOpOutFactory())

        // WHEN - calling migrate on already existing directory should work
        migrator.migrate(MigrateParams(tempDir, mockReader, configJson))

        // THEN - directory still exists
        tempDir.thorg.dataDir.exists() shouldBe true
      }

      it("THEN handles vault with nested path") {
        // GIVEN
        val mockReader = mockk<DendronVaultConfigReader> {
          coEvery { readVaultEntries() } returns listOf(
            DendronVaultEntry("dependencies/localhost/myVault/notes"),
          )
        }
        val tempDir = createTempWorkspaceDirectory()
        val configJson = WorkspaceConfigJson(tempDir.thorg.dataDir.resolve("workspace_config.json").path)
        val migrator = DendronMigratorImpl(NoOpOutFactory())

        // WHEN
        migrator.migrate(MigrateParams(tempDir, mockReader, configJson))

        // THEN
        val result = configJson.read()
        result.vaults.keys shouldContainExactlyInAnyOrder listOf("dependencies/localhost/myVault/notes")
      }

      it("THEN handles multiple vaults with different path styles") {
        // GIVEN
        val mockReader = mockk<DendronVaultConfigReader> {
          coEvery { readVaultEntries() } returns listOf(
            DendronVaultEntry("simple"),
            DendronVaultEntry("nested/path"),
            DendronVaultEntry("deeply/nested/vault/notes"),
          )
        }
        val tempDir = createTempWorkspaceDirectory()
        val configJson = WorkspaceConfigJson(tempDir.thorg.dataDir.resolve("workspace_config.json").path)
        val migrator = DendronMigratorImpl(NoOpOutFactory())

        // WHEN
        migrator.migrate(MigrateParams(tempDir, mockReader, configJson))

        // THEN
        val result = configJson.read()
        result.vaults.keys shouldContainExactlyInAnyOrder listOf(
          "simple",
          "nested/path",
          "deeply/nested/vault/notes",
        )
      }
    }
  }
})

/**
 * Creates a temporary workspace directory with .thorg/data already created.
 */
private suspend fun createTempWorkspaceDirectory(): DirectoryWorkspace {
  val baseDir = tmpNewDirInKotlinOutDir("DendronMigratorImplTest")
  return DirectoryWorkspace.standard(baseDir)
}
