import { WorkspacePathProvider } from '@thorg/core-shared';
import * as vscode from 'vscode';

/**
 * VSCode implementation of WorkspacePathProvider.
 * Gets workspace folder paths from the VSCode workspace API.
 */
export class WorkspacePathProviderVSC implements WorkspacePathProvider {
  getFirstWorkspaceFolderPath(): string | null {
    const folders = vscode.workspace.workspaceFolders;
    return folders && folders.length > 0 ? folders[0].uri.fsPath : null;
  }
}
