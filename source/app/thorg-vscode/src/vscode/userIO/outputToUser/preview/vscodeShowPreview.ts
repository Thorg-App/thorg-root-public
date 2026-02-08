import * as vscode from 'vscode';
import { AbsoluteFilePath } from '@thorg/core';

/**
 * Shows a rendered markdown preview in VSCode for the given file.
 *
 * @param filePath - The path to the markdown file to preview
 * @throws Error if the preview command fails
 */
export async function vscodeShowPreview(filePath: AbsoluteFilePath): Promise<void> {
  const uri = vscode.Uri.file(filePath.path);
  await vscode.commands.executeCommand('markdown.showPreview', uri);
}
