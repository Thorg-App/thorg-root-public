package com.thorg.core.data.dendron.impl

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.Directory
import com.asgard.core.file.directory
import com.asgard.core.file.impl.FilePathFactory
import com.asgard.core.file.impl.filePathAllowsRelativeTo
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.asgard.core.serialization.yaml.InternalYamlList
import com.asgard.core.serialization.yaml.InternalYamlLiteral
import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.core.serialization.yaml.YamlFile
import com.thorg.core.data.core.Vault
import com.thorg.core.data.core.vault.VaultManager
import com.thorg.core.data.dendron.DendronYaml

class DendronYamlImpl(
  val vaultManager: VaultManager,
  val yamlFile: YamlFile,
  val outFactory: OutFactory,
) : DendronYaml {
  private val out: Out = outFactory.getOutForClass(DendronYamlImpl::class)

  override suspend fun getStatedVaults(): List<Vault> {
    val yamlVaults =
      yamlFile.getOrThrow(
        DendronYamlConstants.WORKSPACE,
        DendronYamlConstants.Workspace.VAULTS,
      )

    // Ensure the retrieved element is a list
    require(yamlVaults is InternalYamlList) { "Expected vaults to be a list in dendron.yml" }

    val vaults =
      yamlVaults.value // Access the list elements
        .map {
          require(it is InternalYamlMap) { "Expected vault entry to be a map" }
          it
        } // Ensure each element is a map
        .map {
          val yamlVaultDirectory = getDirectoryFromYamlVault(it)
          vaultManager.getOrCreate(yamlVaultDirectory)
        }

    out.info(
      "Got stated vaults from YAML",
      Val(vaults.map { it.directory.absoluteNormalizedPathStr }, ValType.VAULT_PATHS),
    )

    return vaults
  }

  private fun getDirectoryFromYamlVault(yamlVault: InternalYamlMap): Directory {
    val fsPathElement = yamlVault.value[InternalYamlLiteral(DendronYamlConstants.Vault.FS_PATH)]
    require(fsPathElement is InternalYamlLiteral) { "fsPath must be a string in vault config" }

    val isSelfContained = DendronVaultParsingUtil.isSelfContained(yamlVault)

    var filePath =
      filePathAllowsRelativeTo(
        yamlFile.file.parentDirectory,
        fsPathElement.value,
      )

    if (isSelfContained) {
      filePath = FilePathFactory.addToPath(filePath, DendronYamlConstants.Vault.NOTES)
    }

    return directory(filePath)
  }
}

fun dendronYaml(
  vaultManager: VaultManager,
  yamlFile: YamlFile,
  outFactory: OutFactory,
): DendronYaml = DendronYamlImpl(vaultManager, yamlFile, outFactory)
