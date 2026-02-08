// noinspection ES6PreferShortImport

import { JsonFile } from '../JsonFile';
import { AbsoluteFilePath } from '../../path';
import { FileError } from '../../exception/FileError';
import {
  WorkspaceConfigSimplifiedDocless,
  Vaults,
  createVaultConfig,
} from '@thorg/core-shared';

/**
 * [$THORG_WORKSPACE/.thorg/data/workspace_config.json](thorg://notes/owzao3g9z470tvkvcr2aj02)
 *
 * Represents $WORKSPACE/.thorg/data/workspace_config.json
 *
 * Handles reading and writing of workspace_config.json files with simplified (docless) format.
 *
 * The workspace_config.json file follows a DocVal pattern where each field
 * has a corresponding `__thorg_doc_do_not_edit` field that describes it.
 * This class reads/writes the simplified format (data only) while preserving
 * any unknown fields (including doc fields) during write operations.
 *
 * Full JSON structure (server-side with docs):
 * ```json
 * {
 *   "_doc_format__thorg_doc_do_not_edit": "...",
 *   "_top_level__thorg_doc_do_not_edit": "...",
 *   "vaults": { "notes": {}, "projects/work": {} },
 *   "vaults__thorg_doc_do_not_edit": "..."
 * }
 * ```
 *
 * Simplified/Docless format (what this class works with):
 * ```json
 * {
 *   "vaults": { "notes": {}, "projects/work": {} }
 * }
 * ```
 *
 * @AnchorPoint("anchor_point.FkqmfwslLL6cDPALkCEJKiLy.E")
 */
export class WorkspaceConfigJsonFile extends JsonFile {
  /**
   * Cached raw JSON from the last read operation.
   * Used to preserve unknown fields during write operations.
   */
  private cachedRawJson: Record<string, unknown> | null = null;

  constructor(path: AbsoluteFilePath) {
    super(path);
  }

  /**
   * Reads and parses the workspace_config.json file.
   *
   * Validates that all required data fields are present. Doc fields
   * (ending in `__thorg_doc_do_not_edit`) are optional during read and
   * will be ignored.
   *
   * @returns The parsed workspace configuration data (simplified, without doc fields)
   * @throws FileError if the file is missing required data fields or is malformed
   */
  async readSimplified(): Promise<WorkspaceConfigSimplifiedDocless> {
    const rawJson = await this.readRawJson();

    // Cache raw JSON to preserve unknown fields during write
    this.cachedRawJson = rawJson;

    return this.parseAndValidate(rawJson);
  }

  /**
   * Writes workspace configuration data to the workspace_config.json file.
   *
   * Writes only the simplified data fields. Doc fields (`*__thorg_doc_do_not_edit`)
   * are managed by the Kotlin server.
   *
   * Unknown fields from a previous `readSimplified()` operation are preserved to support
   * forward compatibility with future config versions.
   *
   * @param config The workspace configuration data to write (simplified format)
   * @throws FileError if writing fails
   */
  async writeSimplified(config: WorkspaceConfigSimplifiedDocless): Promise<void> {
    const simplifiedFields: Record<string, unknown> = {
      vaults: config.vaults,
    };

    // Merge with cached JSON to preserve unknown fields (including doc fields)
    const jsonStructure = this.cachedRawJson !== null
      ? { ...this.cachedRawJson, ...simplifiedFields }
      : simplifiedFields;

    await this.writeJson(jsonStructure);
  }

  /**
   * Clears the cached raw JSON.
   * Useful for testing or when you want to ensure a fresh read.
   */
  clearCache(): void {
    this.cachedRawJson = null;
  }

  private async readRawJson(): Promise<Record<string, unknown>> {
    try {
      return await this.readJson<Record<string, unknown>>();
    } catch (error: unknown) {
      throw new FileError({
        message: 'Failed to read workspace_config.json file.',
        filePath: this.path,
        cause: error instanceof Error ? error : new Error(String(error)),
      });
    }
  }

  /**
   * Parses and validates the raw JSON structure.
   *
   * Doc fields (`*__thorg_doc_do_not_edit`) are not validated during read - they
   * are auto-generated documentation that is managed by the server.
   */
  private parseAndValidate(rawJson: Record<string, unknown>): WorkspaceConfigSimplifiedDocless {
    const vaults = this.extractVaults(rawJson);
    return { vaults };
  }

  /**
   * Extracts the vaults data field (ignores doc field).
   */
  private extractVaults(obj: Record<string, unknown>): Vaults {
    if (!('vaults' in obj)) {
      throw new FileError({
        message: 'Missing required field [vaults] in workspace_config.json.',
        filePath: this.path,
      });
    }

    const vaultsRaw = obj['vaults'];

    if (typeof vaultsRaw !== 'object' || vaultsRaw === null || Array.isArray(vaultsRaw)) {
      throw new FileError({
        message: 'Field [vaults] must be an object in workspace_config.json.',
        filePath: this.path,
      });
    }

    // Convert the vaults map to proper Vaults type
    // Note: VaultConfig is currently empty, so we discard any vault-specific
    // content from the JSON and create fresh VaultConfig instances. When
    // VaultConfig gains fields in the future, this will need to parse them.
    const vaultsObject = vaultsRaw as Record<string, unknown>;
    const result: Vaults = {};

    for (const key of Object.keys(vaultsObject)) {
      result[key] = createVaultConfig();
    }

    return result;
  }
}
