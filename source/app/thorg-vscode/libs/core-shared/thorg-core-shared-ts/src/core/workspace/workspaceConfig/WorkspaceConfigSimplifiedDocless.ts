import { Vaults } from './Vaults';

/**
 * Simplified workspace configuration data without documentation fields.
 *
 * This represents the logical content of workspace_config.json without the
 * `__thorg_doc_do_not_edit` documentation fields that are managed by the server.
 *
 * The full JSON file includes documentation fields alongside each field:
 * ```json
 * {
 *   "_doc_format__thorg_doc_do_not_edit": "...",
 *   "_top_level__thorg_doc_do_not_edit": "...",
 *   "vaults": { "notes": {}, "projects/work": {} },
 *   "vaults__thorg_doc_do_not_edit": "..."
 * }
 * ```
 *
 * This interface represents only the data values (simplified, docless):
 * ```json
 * {
 *   "vaults": { "notes": {}, "projects/work": {} }
 * }
 * ```
 *
 * Mirrors Kotlin: com.thorg.core.data.config.workspaceJsonConfig.WorkspaceConfigData
 */
export interface WorkspaceConfigSimplifiedDocless {
  /**
   * Map of vault relative paths to their configurations.
   */
  readonly vaults: Vaults;
}

/**
 * Creates a new WorkspaceConfigSimplifiedDocless instance.
 */
export function createWorkspaceConfigSimplifiedDocless(
  vaults: Vaults
): WorkspaceConfigSimplifiedDocless {
  return { vaults };
}
