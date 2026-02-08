package com.thorg.core.data.dendron.impl

import com.asgard.core.serialization.yaml.InternalYamlLiteral
import com.asgard.core.serialization.yaml.InternalYamlMap

object DendronYamlConstants {
  const val WORKSPACE = "workspace"

  object Workspace {
    const val VAULTS = "vaults"
  }

  object Vault {
    const val FS_PATH = "fsPath"
    const val NOTES = "notes"
    const val SELF_CONTAINED = "selfContained"
  }
}

/**
 * Shared utility for parsing Dendron vault YAML configuration.
 *
 * Used by both [DendronYamlImpl] and [DendronVaultConfigReaderImpl] to avoid
 * duplicating vault parsing logic (DRY principle).
 */
object DendronVaultParsingUtil {
  /**
   * Parses selfContained field from vault YAML config.
   *
   * Self-contained vaults store notes in a 'notes' subdirectory.
   * See: https://wiki.dendron.so/notes/o4i7a81j778jyh7wql0nacb/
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
   *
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
