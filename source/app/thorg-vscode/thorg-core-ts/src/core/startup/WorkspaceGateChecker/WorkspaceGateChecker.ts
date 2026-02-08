import * as fs from 'fs/promises';
import * as path from 'path';
import { Out, OutFactory, Val, ValType } from '@thorg/core-shared';

/**
 * Result of the workspace gate check.
 *
 * This is a check at a SINGLE directory level - NOT walking up the hierarchy.
 */
export type WorkspaceGateResult = WorkspaceGatePass | WorkspaceGateFail;

export type WorkspaceGatePass = {
  readonly passed: true;
  readonly foundFile: 'workspace_config.json' | 'dendron.yml';
};

export type WorkspaceGateFail = {
  readonly passed: false;
  readonly checkedDirectory: string;
};

/**
 * Workspace gate checker that verifies if a directory is a Thorg workspace
 * by checking for specific config files at that directory level ONLY.
 *
 * Only looks at the specified directory (does NOT walk up the hierarchy).
 * Used to gate server startup.
 *
 * Checks for (in order):
 * 1. `.thorg/data/workspace_config.json` (modern Thorg workspace)
 * 2. `dendron.yml` (legacy Dendron workspace)
 *
 * @AnchorPoint("anchor_point.WorkspaceGateChecker.main")
 */
export class WorkspaceGateChecker {
  private readonly out: Out;

  constructor(outFactory: OutFactory) {
    this.out = outFactory.getOutForClass('WorkspaceGateChecker');
  }

  /**
   * Checks if the given directory is a Thorg workspace by looking for config files
   * at that exact directory level (does NOT walk up the hierarchy).
   *
   * @param directoryPath The directory to check for workspace config files
   * @returns WorkspaceGateResult indicating whether the gate passed or failed
   */
  async checkDirectory(directoryPath: string): Promise<WorkspaceGateResult> {
    const resolvedPath = path.resolve(directoryPath);

    this.out.debugNoWaiting(
      'workspace_gate_check_started',
      new Val(resolvedPath, ValType.PATH_STR, 'directory')
    );

    // Check for modern Thorg workspace config first
    const workspaceConfigPath = path.join(resolvedPath, '.thorg', 'data', 'workspace_config.json');
    if (await this.fileExists(workspaceConfigPath)) {
      this.out.debugNoWaiting(
        'workspace_gate_passed_config_json',
        new Val(resolvedPath, ValType.PATH_STR, 'directory')
      );
      return { passed: true, foundFile: 'workspace_config.json' };
    }

    // Check for legacy Dendron workspace
    const dendronYmlPath = path.join(resolvedPath, 'dendron.yml');
    if (await this.fileExists(dendronYmlPath)) {
      this.out.debugNoWaiting(
        'workspace_gate_passed_dendron_yml',
        new Val(resolvedPath, ValType.PATH_STR, 'directory')
      );
      return { passed: true, foundFile: 'dendron.yml' };
    }

    this.out.debugNoWaiting(
      'workspace_gate_failed',
      new Val(resolvedPath, ValType.PATH_STR, 'directory')
    );

    return { passed: false, checkedDirectory: resolvedPath };
  }

  private async fileExists(filePath: string): Promise<boolean> {
    try {
      await fs.access(filePath);
      return true;
    } catch {
      return false;
    }
  }
}
