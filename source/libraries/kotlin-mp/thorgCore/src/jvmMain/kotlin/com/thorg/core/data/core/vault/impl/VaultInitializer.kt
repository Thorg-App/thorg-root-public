package com.thorg.core.data.core.vault.impl

import com.asgard.core.file.impl.listDirectories
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.asgard.core.serialization.yaml.YamlMapper
import com.thorg.core.data.config.workspaceJsonConfig.WorkspaceConfigJson
import com.thorg.core.data.config.workspaceJsonConfig.dendronMigrator.DendronMigrator
import com.thorg.core.data.config.workspaceJsonConfig.dendronMigrator.MigrateParams
import com.thorg.core.data.config.workspaceJsonConfig.dendronMigrator.dendronVaultConfigReader
import com.thorg.core.data.core.Vault
import com.thorg.core.data.core.vault.VaultConfigSnapshot
import com.thorg.core.data.core.vault.VaultConfigStore
import com.thorg.core.data.core.vault.VaultManager
import com.thorg.core.data.core.vault.VaultRegistry
import com.thorg.core.data.environment.directories.DirectoryWorkspace

/**
 * Internal class responsible for one-time vault initialization.
 *
 * Reads vault configuration from the appropriate source:
 * 1. workspace_config.json (if exists)
 * 2. dendron.yml (migrate first, then use workspace_config.json)
 * 3. Child directories fallback (auto-persists discovered vaults)
 *
 * Populates the VaultRegistry and ensures VaultConfigStore is in sync.
 */
internal class VaultInitializer(
    private val workspaceDir: DirectoryWorkspace,
    private val vaultRegistry: VaultRegistry,
    private val vaultConfigStore: VaultConfigStore,
    private val vaultFactory: VaultFactory,
    private val outFactory: OutFactory,
    private val yamlMapper: YamlMapper,
    private val dendronMigrator: DendronMigrator,
    private val workspaceConfigJson: WorkspaceConfigJson,
) {
    private val out: Out = outFactory.getOutForClass(VaultInitializer::class)

    /**
     * Initializes vaults from the appropriate source.
     *
     * @return List of initialized vaults
     */
    suspend fun initialize(): List<Vault> {
        val workspaceConfigFile = workspaceDir.thorg.dataDir.resolve("workspace_config.json")

        // Priority 1: workspace_config.json exists
        if (workspaceConfigFile.exists()) {
            out.info("using_workspace_config_json")
            return initializeFromConfigStore()
        }

        // Priority 2: dendron.yml exists -> migrate -> use new config
        val dendronYamlFile = workspaceDir.resolve("dendron.yml")
        if (dendronYamlFile.exists()) {
            out.info("migrating_dendron_yaml_to_workspace_config")

            val dendronVaultConfigReader = dendronVaultConfigReader(
                yamlMapper.fromYamlFile(dendronYamlFile)
            )

            dendronMigrator.migrate(
                MigrateParams(
                    workspaceDirectory = workspaceDir,
                    dendronVaultConfigReader = dendronVaultConfigReader,
                    workspaceConfigJson = workspaceConfigJson,
                )
            )

            return initializeFromConfigStore()
        }

        // Priority 3: Fall back to child directories (and persist them)
        out.info("using_child_directories_fallback")
        return initializeFromChildDirectoriesAndPersist()
    }

    private suspend fun initializeFromConfigStore(): List<Vault> {
        val snapshot = vaultConfigStore.read()
            ?: return emptyList()

        return snapshot.vaultRelativePaths.map { relativePath ->
            val vaultDir = workspaceDir.resolveDirectory(relativePath)
            val vault = vaultFactory.create(vaultDir)
            vaultRegistry.add(vault)
            vault
        }
    }

    private suspend fun initializeFromChildDirectoriesAndPersist(): List<Vault> {
        val directories = workspaceDir
            .listDirectories()
            .filter { it.isHidden.not() }

        val vaults = directories.map { dir ->
            val vault = vaultFactory.create(dir)
            vaultRegistry.add(vault)
            vault
        }

        // Persist discovered vaults per TOP_LEVEL_AGENT decision
        if (vaults.isNotEmpty()) {
            val relativePaths = directories.map { dir: com.asgard.core.file.Directory ->
                dir.path.relativeTo(workspaceDir.path).relativeNormalizedPathStr
            }.toSet()
            vaultConfigStore.write(VaultConfigSnapshot(relativePaths))
        }

        return vaults
    }
}

/**
 * Internal factory for creating Vault instances.
 *
 * Encapsulates the creation of VaultImpl instances, keeping the implementation
 * detail hidden from VaultManager.
 */
internal interface VaultFactory {
    fun create(directory: com.asgard.core.file.Directory): Vault
}

/**
 * Standard implementation of [VaultFactory].
 */
internal class VaultFactoryImpl(
    private val outFactory: OutFactory,
) : VaultFactory {
    override fun create(directory: com.asgard.core.file.Directory): Vault {
        return VaultImpl(directory, outFactory)
    }
}
