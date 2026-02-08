package com.thorg.core.data.config.workspaceJsonConfig

import com.asgard.core.serialization.AsgardJson
import com.asgard.core.serialization.AsgardJsonElementSerializable
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * Vault configuration within a workspace.
 *
 * Currently represents an empty configuration object, but may be extended
 * in the future with vault-specific settings.
 */
@Serializable
class VaultConfig : AsgardJsonElementSerializable {
  override fun toJsonElement(): JsonElement = AsgardJson.toJsonElement(serializer(), this)
}

/**
 * Map of vault relative paths to their configurations.
 *
 * Keys are relative paths from workspace root to vault directory in Unix format.
 *
 * Example:
 * ```kotlin
 * mapOf(
 *   "notes" to VaultConfig(),
 *   "projects/work" to VaultConfig()
 * )
 * ```
 */
typealias Vaults = Map<String, VaultConfig>

/**
 * The complete workspace configuration data structure.
 *
 * This represents the parsed content of workspace_config.json file.
 * The actual JSON file includes documentation fields (ending with `__thorg_doc_do_not_edit`) alongside each field,
 * but this class represents only the data values.
 *
 * Example:
 * ```kotlin
 * WorkspaceConfigData(
 *   vaults = mapOf(
 *     "notes" to VaultConfig(),
 *     "projects/work" to VaultConfig()
 *   )
 * )
 * ```
 */
data class WorkspaceConfigData(
  /**
   * Map of vault relative paths to their configurations.
   */
  val vaults: Vaults
)
