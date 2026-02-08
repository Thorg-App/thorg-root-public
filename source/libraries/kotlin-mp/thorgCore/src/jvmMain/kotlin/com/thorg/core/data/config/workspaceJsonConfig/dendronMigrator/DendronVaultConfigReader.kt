package com.thorg.core.data.config.workspaceJsonConfig.dendronMigrator

import com.asgard.core.serialization.yaml.InternalYamlList
import com.asgard.core.serialization.yaml.InternalYamlLiteral
import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.core.serialization.yaml.YamlFile
import com.thorg.core.data.dendron.impl.DendronVaultParsingUtil
import com.thorg.core.data.dendron.impl.DendronYamlConstants

/**
 * Reads vault configuration entries from dendron.yml.
 *
 * This is a lightweight reader specifically for migration purposes.
 * Unlike [DendronYaml], it does not create full [Vault] instances,
 * only extracts the vault paths needed for workspace_config.json.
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
) : DendronVaultConfigReader {

  override suspend fun readVaultEntries(): List<DendronVaultEntry> {
    val yamlVaults = try {
      yamlFile.getOrThrow(
        DendronYamlConstants.WORKSPACE,
        DendronYamlConstants.Workspace.VAULTS,
      )
    } catch (e: Exception) {
      throw DendronYamlParseException(
        "Failed to read vaults from dendron.yml: ${e.message}",
        yamlFile.file.path,
        e,
      )
    }

    if (yamlVaults !is InternalYamlList) {
      throw DendronYamlParseException(
        "Expected vaults to be a list in dendron.yml",
        yamlFile.file.path,
      )
    }

    return yamlVaults.value.mapIndexed { index, element ->
      if (element !is InternalYamlMap) {
        throw DendronYamlParseException(
          "Expected vault entry at index [$index] to be a map",
          yamlFile.file.path,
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
        yamlFile.file.path,
      )
    }

    val fsPath = fsPathElement.value
    val isSelfContained = DendronVaultParsingUtil.isSelfContained(yamlVault)
    val resolvedPath = DendronVaultParsingUtil.resolveNotesPath(fsPath, isSelfContained)

    return DendronVaultEntry(fsPath = resolvedPath)
  }
}

/** Factory function for creating [DendronVaultConfigReader]. */
fun dendronVaultConfigReader(yamlFile: YamlFile): DendronVaultConfigReader =
  DendronVaultConfigReaderImpl(yamlFile)
