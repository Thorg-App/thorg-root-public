import * as vscode from 'vscode';

/**
 * Manages a workspace-scoped flag that indicates a walkthrough should be
 * shown after a workspace has been initialized and VSCode has reloaded.
 *
 * The flag is set in InitializeWorkspaceHandler before triggering a reload,
 * and consumed in Initializer after the reload completes.
 *
 * Uses `workspaceState` for persistence because:
 * - The flag must persist across VSCode reload
 * - The flag must be workspace-specific (not affect other workspaces)
 *
 * @AnchorPoint("anchor_point.PendingWalkthroughFlagManager.main")
 */
export class PendingWalkthroughFlagManager {
  private static readonly STATE_KEY = 'thorg.pendingWalkthroughFromInit';

  constructor(private readonly workspaceState: vscode.Memento) {}

  /**
   * Sets the flag indicating that the walkthrough should be opened
   * after the next reload.
   */
  async setFlag(): Promise<void> {
    await this.workspaceState.update(PendingWalkthroughFlagManager.STATE_KEY, true);
  }

  /**
   * Atomically checks if the flag is set and clears it.
   *
   * @returns true if the flag was set (and is now cleared), false otherwise
   */
  async consumeFlag(): Promise<boolean> {
    const wasSet = this.workspaceState.get<boolean>(
      PendingWalkthroughFlagManager.STATE_KEY,
      false
    );
    if (wasSet) {
      await this.workspaceState.update(PendingWalkthroughFlagManager.STATE_KEY, undefined);
    }
    return wasSet;
  }
}
