import * as vscode from 'vscode';
import {
  AbsoluteFilePath,
  DirectoryWorkspace,
  WorkspaceGateChecker,
  ThorgCoreConstants,
} from '@thorg/core';
import { Out, OutFactory, Val, ValType, runWithDelayOrRightAway } from '@thorg/core-shared';

// ---- Types ----

export type WorkspaceGateCheckResult = WorkspaceGateCheckPassed | WorkspaceGateCheckFailed;

export type WorkspaceGateCheckPassed = {
  readonly passed: true;
  readonly workspaceDirectory: DirectoryWorkspace;
  readonly startPath: string;
};

export type WorkspaceGateCheckFailed = {
  readonly passed: false;
  readonly checkedDirectory: string | undefined;
};

// ---- Functions ----

/**
 * Performs a gate check to verify if the start directory
 * is recognized as a Thorg workspace (contains workspace config files).
 *
 * This check does NOT walk up the directory hierarchy.
 * It only checks at the exact start directory level.
 *
 * For multi-root workspaces, only the first workspace folder (index 0) is checked.
 */
export async function performWorkspaceGateCheck(
  out: Out,
  outFactory: OutFactory
): Promise<WorkspaceGateCheckResult> {
  const startDirectory = getStartDirectory();

  if (startDirectory === undefined) {
    out.debugNoWaiting('workspace_gate_check_no_start_directory');
    return { passed: false, checkedDirectory: undefined };
  }

  const gateChecker = new WorkspaceGateChecker(outFactory);
  const result = await gateChecker.checkDirectory(startDirectory);

  if (!result.passed) {
    return { passed: false, checkedDirectory: startDirectory };
  }

  const workspaceDirectory = new DirectoryWorkspace(new AbsoluteFilePath(startDirectory));

  out.infoNoWaiting(
    'workspace_gate_check_passed',
    new Val(startDirectory, ValType.PATH_STR, 'workspace_directory')
  );

  return {
    passed: true,
    workspaceDirectory,
    startPath: startDirectory,
  };
}

/**
 * Gets the start directory from VSCode workspace folders.
 * Returns the first workspace folder (index 0), or undefined if no workspace is open.
 *
 * For single folder workspace: Returns that folder.
 * For multi-root workspace: Returns only the first/top-level workspace folder.
 */
export function getStartDirectory(): string | undefined {
  const workspaceFolders = vscode.workspace.workspaceFolders;
  if (!workspaceFolders || workspaceFolders.length === 0) {
    return undefined;
  }
  return workspaceFolders[0].uri.fsPath;
}

/**
 * Shows an info message when the start directory is not recognized as a Thorg workspace.
 * Includes a button to initialize the workspace.
 *
 * NOTE: This function does NOT await the message - it shows the notification after a small
 * delay and returns immediately. This prevents blocking extension activation on user interaction.
 * The delay helps ensure the message isn't lost during VSCode startup.
 *
 * @see ThorgCoreConstants.VSCode.ShowMessage.DelayOnStartMillis
 */
export function showWorkspaceNotRecognizedMessage(): void {
  const INITIALIZE_BUTTON = 'Initialize Workspace';
  const delay = ThorgCoreConstants.VSCode.ShowMessage.DelayOnStartMillis;

  // Fire and forget with delay - don't block on user interaction
  runWithDelayOrRightAway(() => {
    vscode.window
      .showInformationMessage(
        'Starting directory is not recognized as a Thorg workspace. Thorg server will not start.',
        INITIALIZE_BUTTON
      )
      .then((selection) => {
        if (selection === INITIALIZE_BUTTON) {
          vscode.commands.executeCommand('thorg.workspace.initialize');
        }
      });
  }, delay);
}
