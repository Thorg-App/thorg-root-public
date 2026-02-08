/**
 * Result of a successful workspace initialization.
 */
export interface WorkspaceInitResult {
  /** Always true for a successful result. */
  readonly success: true;
  /** The absolute path to the created vault directory. */
  readonly vaultPath: string;
}

/**
 * Creates a WorkspaceInitResult.
 */
export function createWorkspaceInitResult(vaultPath: string): WorkspaceInitResult {
  return {
    success: true,
    vaultPath,
  };
}
