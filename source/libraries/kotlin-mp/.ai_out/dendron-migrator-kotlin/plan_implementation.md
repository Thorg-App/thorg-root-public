# Implementation Details (Revised)

## 1. DendronVaultParsingUtil

Location: `thorgCore/src/commonMain/kotlin/com/thorg/core/data/dendron/impl/DendronYamlConstants.kt`

```kotlin
/**
 * Shared utility for parsing Dendron vault YAML configuration.
 * Used by both DendronYamlImpl and DendronVaultConfigReaderImpl.
 */
object DendronVaultParsingUtil {
    /**
     * Parses selfContained field from vault YAML config.
     * Self-contained vaults store notes in a 'notes' subdirectory.
     * https://wiki.dendron.so/notes/o4i7a81j778jyh7wql0nacb/
     */
    fun isSelfContained(yamlVault: InternalYamlMap): Boolean {
        val selfContainedValue = yamlVault.value[InternalYamlLiteral(DendronYamlConstants.Vault.SELF_CONTAINED)]
        return when (selfContainedValue) {
            is InternalYamlLiteral -> selfContainedValue.value.equals("true", ignoreCase = true)
            else -> false
        }
    }

    /**
     * Resolves the notes path for a vault, appending /notes for self-contained vaults.
     * Uses "/" as separator (Unix-style) since these are relative paths stored as strings,
     * not platform-specific file paths.
     */
    fun resolveNotesPath(baseFsPath: String, isSelfContained: Boolean): String {
        return if (isSelfContained) {
            "$baseFsPath/${DendronYamlConstants.Vault.NOTES}"
        } else {
            baseFsPath
        }
    }
}
```

## 2. DendronYamlParseException

Location: `thorgCore/src/commonMain/kotlin/com/thorg/core/data/config/workspaceJsonConfig/dendronMigrator/DendronYamlParseException.kt`

```kotlin
package com.thorg.core.data.config.workspaceJsonConfig.dendronMigrator

import com.asgard.core.exception.AsgardUserCausedException
import com.asgard.core.file.FilePath

/**
 * Exception thrown when parsing dendron.yml fails.
 */
class DendronYamlParseException(
    message: String,
    val filePath: FilePath? = null,
    cause: Throwable? = null
) : AsgardUserCausedException(message, cause)
```

## 3. DendronVaultEntry

Location: `thorgCore/src/commonMain/kotlin/com/thorg/core/data/config/workspaceJsonConfig/dendronMigrator/DendronVaultEntry.kt`

```kotlin
package com.thorg.core.data.config.workspaceJsonConfig.dendronMigrator

/**
 * Simplified vault entry from dendron.yml for migration purposes.
 */
data class DendronVaultEntry(
    /**
     * Filesystem path to vault, relative to workspace root.
     * For self-contained vaults, includes the '/notes' subdirectory.
     */
    val fsPath: String
)
```

## 4. DendronVaultConfigReader

Location: `thorgCore/src/commonMain/kotlin/com/thorg/core/data/config/workspaceJsonConfig/dendronMigrator/DendronVaultConfigReader.kt`

```kotlin
package com.thorg.core.data.config.workspaceJsonConfig.dendronMigrator

import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.asgard.core.serialization.yaml.InternalYamlList
import com.asgard.core.serialization.yaml.InternalYamlLiteral
import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.core.serialization.yaml.YamlFile
import com.thorg.core.data.dendron.impl.DendronYamlConstants
import com.thorg.core.data.dendron.impl.DendronVaultParsingUtil

/**
 * Reads vault configuration entries from dendron.yml.
 *
 * This is a lightweight reader specifically for migration purposes.
 * Unlike [DendronYaml], it does not create full [Vault] instances.
 */
interface DendronVaultConfigReader {
    /**
     * Reads all vault entries from dendron.yml.
     *
     * @return List of vault entries with relative paths
     * @throws DendronYamlParseException if parsing fails
     */
    suspend fun readVaultEntries(): List<DendronVaultEntry>
}

/**
 * Implementation of [DendronVaultConfigReader].
 */
class DendronVaultConfigReaderImpl(
    private val yamlFile: YamlFile,
    private val outFactory: OutFactory
) : DendronVaultConfigReader {
    private val out: Out = outFactory.getOutForClass(DendronVaultConfigReaderImpl::class)

    override suspend fun readVaultEntries(): List<DendronVaultEntry> {
        val yamlVaults = try {
            yamlFile.getOrThrow(
                DendronYamlConstants.WORKSPACE,
                DendronYamlConstants.Workspace.VAULTS
            )
        } catch (e: Exception) {
            throw DendronYamlParseException(
                "Failed to read vaults from dendron.yml: ${e.message}",
                yamlFile.file.path,
                e
            )
        }

        if (yamlVaults !is InternalYamlList) {
            throw DendronYamlParseException(
                "Expected vaults to be a list in dendron.yml",
                yamlFile.file.path
            )
        }

        return yamlVaults.value.mapIndexed { index, element ->
            if (element !is InternalYamlMap) {
                throw DendronYamlParseException(
                    "Expected vault entry at index [$index] to be a map",
                    yamlFile.file.path
                )
            }
            parseVaultEntry(element, index)
        }
    }

    private fun parseVaultEntry(yamlVault: InternalYamlMap, index: Int): DendronVaultEntry {
        val fsPathElement = yamlVault.value[InternalYamlLiteral(DendronYamlConstants.Vault.FS_PATH)]
        if (fsPathElement !is InternalYamlLiteral) {
            throw DendronYamlParseException(
                "Missing or invalid fsPath at vault index [$index]",
                yamlFile.file.path
            )
        }

        val fsPath = fsPathElement.value
        val isSelfContained = DendronVaultParsingUtil.isSelfContained(yamlVault)
        val resolvedPath = DendronVaultParsingUtil.resolveNotesPath(fsPath, isSelfContained)

        return DendronVaultEntry(fsPath = resolvedPath)
    }
}

/** Factory function for creating [DendronVaultConfigReader]. */
fun dendronVaultConfigReader(yamlFile: YamlFile, outFactory: OutFactory): DendronVaultConfigReader =
    DendronVaultConfigReaderImpl(yamlFile, outFactory)
```

## 5. DendronMigrator

Location: `thorgCore/src/commonMain/kotlin/com/thorg/core/data/config/workspaceJsonConfig/dendronMigrator/DendronMigrator.kt`

```kotlin
package com.thorg.core.data.config.workspaceJsonConfig.dendronMigrator

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.thorg.core.data.config.workspaceJsonConfig.VaultConfig
import com.thorg.core.data.config.workspaceJsonConfig.Vaults
import com.thorg.core.data.config.workspaceJsonConfig.WorkspaceConfigData
import com.thorg.core.data.config.workspaceJsonConfig.WorkspaceConfigJson
import com.thorg.core.data.environment.directories.DirectoryWorkspace

/**
 * Parameters for vault migration.
 */
data class MigrateParams(
    val workspaceDirectory: DirectoryWorkspace,
    val dendronVaultConfigReader: DendronVaultConfigReader,
    val workspaceConfigJson: WorkspaceConfigJson,
)

/**
 * Migrates vault configuration from dendron.yml to workspace_config.json.
 *
 * This migrator reads vault entries from dendron.yml and writes them
 * to workspace_config.json format. It only migrates the vault file paths,
 * not other vault properties.
 *
 * The migration does NOT modify dendron.yml - it only reads from it and
 * writes to workspace_config.json.
 */
interface DendronMigrator {
    /**
     * Migrates vaults from dendron.yml to workspace_config.json.
     *
     * Reads all vaults from dendron.yml and writes them to workspace_config.json.
     * Vault paths (fsPath from DendronVaultEntry) become keys in the vaults map,
     * with empty VaultConfig as values.
     *
     * @param params Migration parameters
     */
    suspend fun migrate(params: MigrateParams)
}

/**
 * Implementation of [DendronMigrator].
 */
class DendronMigratorImpl(
    private val outFactory: OutFactory
) : DendronMigrator {
    private val out: Out = outFactory.getOutForClass(DendronMigratorImpl::class)

    override suspend fun migrate(params: MigrateParams) {
        out.info("starting_dendron_migration")

        // Ensure .thorg/data directory exists
        params.workspaceDirectory.thorg.dataDir.mkdirs()

        val dendronVaults = params.dendronVaultConfigReader.readVaultEntries()

        out.info("found_dendron_vaults", Val(dendronVaults.size, ValType.COUNT, "vault-count"))

        // Convert to WorkspaceConfigJson format
        // Key is the vault fsPath, value is empty VaultConfig
        val vaults: Vaults = dendronVaults.associate { vault ->
            vault.fsPath to VaultConfig()
        }

        params.workspaceConfigJson.write(WorkspaceConfigData(vaults = vaults))

        out.info("dendron_migration_completed")
    }
}

/** Factory function for creating [DendronMigrator]. */
fun dendronMigrator(outFactory: OutFactory): DendronMigrator = DendronMigratorImpl(outFactory)
```

## 6. Refactor DendronYamlImpl

Update `DendronYamlImpl.isSelfContained()` and `getDirectoryFromYamlVault()` to use `DendronVaultParsingUtil`:

```kotlin
// Replace:
private fun isSelfContained(yamlVault: InternalYamlMap): Boolean { ... }

// With usage of shared utility:
private fun getDirectoryFromYamlVault(yamlVault: InternalYamlMap): Directory {
    val fsPathElement = yamlVault.value[InternalYamlLiteral(DendronYamlConstants.Vault.FS_PATH)]
    require(fsPathElement is InternalYamlLiteral) { "fsPath must be a string in vault config" }

    val isSelfContained = DendronVaultParsingUtil.isSelfContained(yamlVault)
    var filePath = filePathAllowsRelativeTo(yamlFile.file.parentDirectory, fsPathElement.value)

    if (isSelfContained) {
        filePath = FilePathFactory.addToPath(filePath, DendronYamlConstants.Vault.NOTES)
    }

    return directory(filePath)
}
```
