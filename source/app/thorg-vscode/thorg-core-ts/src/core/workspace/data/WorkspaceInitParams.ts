import { Directory } from '../../file/directory/Directory';

/**
 * Parameters for initializing a Thorg workspace.
 */
export interface WorkspaceInitParams {
  /** The root directory where the workspace will be initialized. */
  readonly startDirectory: Directory;
  /** The relative path from startDirectory to the vault directory (e.g., "notes"). */
  readonly vaultRelativePath: string;
}
