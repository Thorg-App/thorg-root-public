import * as vscode from 'vscode';
import { StringPathUtil } from '@thorg/core';
import { VSCodeGitUtil } from '../VSCodeGitUtil';
import { GetModifiedFilesResult } from '../data';
import { ExtensionMissingError } from '../exception/ExtensionMissingError';

/** Wrapper around VSCode git utility.  */
export class VSCodeGitUtilImpl implements VSCodeGitUtil {
  constructor() {}

  /** This method is mimicking functionality that was found in vscode code
   *  [git.closeAllUnmodifiedEditors]
   *  https://github.com/microsoft/vscode/blob/2ba4fa412dcbe9ac1e38e6bca91cf1499daaab57/extensions/git/src/commands.ts#L4451 */
  async getModifiedFiles(): Promise<GetModifiedFilesResult> {
    const gitExtension = vscode.extensions.getExtension('vscode.git');

    if (!gitExtension || !gitExtension.exports) {
      throw ExtensionMissingError.createForGitExtension();
    }

    // Type inference from the git extension API
    const git = gitExtension.exports.getAPI(1) as {
      repositories: Array<{
        state: {
          indexChanges: Array<{ uri: vscode.Uri }>;
          workingTreeChanges: Array<{ uri: vscode.Uri }>;
          mergeChanges: Array<{ uri: vscode.Uri }>;
          untrackedChanges: Array<{ uri: vscode.Uri }>;
        };
      }>;
    };

    // Collect all files with changes according to git
    const modifiedFiles = new Set<string>();

    for (const repository of git.repositories) {
      const addChange = (change: { uri: vscode.Uri }) =>
        modifiedFiles.add(StringPathUtil.normalizePath(change.uri.fsPath));

      repository.state.indexChanges.forEach(addChange);
      repository.state.workingTreeChanges.forEach(addChange);
      repository.state.mergeChanges.forEach(addChange);
      repository.state.untrackedChanges.forEach(addChange);
    }

    return {
      modifiedFiles: Array.from(modifiedFiles),
    };
  }
}
