/**
 * Vault configuration within a workspace.
 *
 * Currently represents an empty configuration object, but may be extended
 * in the future with vault-specific settings.
 *
 * Mirrors Kotlin: com.thorg.core.data.config.workspaceJsonConfig.VaultConfig
 */
export interface VaultConfig {
  // Currently empty - will be extended with vault-specific settings in the future
}

/**
 * Creates a new empty VaultConfig.
 */
export function createVaultConfig(): VaultConfig {
  return {};
}
