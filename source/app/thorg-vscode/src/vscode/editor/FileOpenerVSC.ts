import { FileOpener } from '@thorg/core-shared';
import * as vscode from 'vscode';

/**
 * VSCode implementation of FileOpener.
 * Opens files in the VSCode editor by absolute path.
 */
export class FileOpenerVSC implements FileOpener {
  async openFilePath(absolutePath: string): Promise<void> {
    const document = await vscode.workspace.openTextDocument(absolutePath);
    await vscode.window.showTextDocument(document);
  }
}
