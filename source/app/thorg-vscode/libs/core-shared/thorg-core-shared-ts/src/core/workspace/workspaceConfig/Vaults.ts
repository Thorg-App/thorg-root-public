import { VaultConfig } from './VaultConfig';

/**
 * Map of vault relative paths to their configurations.
 *
 * Keys are relative paths from workspace root to vault directory in Unix format.
 *
 * Example:
 * ```typescript
 * const vaults: Vaults = {
 *   "notes": {},
 *   "projects/work": {}
 * };
 * ```
 *
 * Mirrors Kotlin: com.thorg.core.data.config.workspaceJsonConfig.Vaults
 */
export type Vaults = Record<string, VaultConfig>;
