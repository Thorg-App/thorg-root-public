import { NamedCommand } from '../../../../startup';
import * as vscode from 'vscode';
import { ThorgViewTypes } from '../../../../webview/util/ThorgViewTypes';
import { StringPathUtil } from '@thorg/core';
import { VSCodeGitUtil } from '../../../../util/git';

/**
 * [thorg.noteEditor.multiple.git.closeAllUnmodifiedEditors](thorg://notes/heviqjj40ombqqd1oeecuen)
 *
 * This commands aims to close all editors that are unmodified like git.closeAllUnmodifiedEditors
 * But keep thorg webviews open.  */
export class CloseAllUnmodifiedEditorsCommand implements NamedCommand {
  get id(): string {
    return 'thorg.noteEditor.multiple.git.closeAllUnmodifiedEditors';
  }

  constructor(private readonly vscodeGitUtil: VSCodeGitUtil) {}

  private async execute(): Promise<void> {
    const result = await this.vscodeGitUtil.getModifiedFiles();
    const modifiedFilesSet = new Set(result.modifiedFiles);

    const tabsToClose: vscode.Tab[] = [];
    for (const tab of vscode.window.tabGroups.all.flatMap((g) => g.tabs)) {
      // Keep Thorg webviews open
      const isThorgWebview =
        tab.input &&
        (ThorgViewTypes.isThorgViewType((tab.input as any).viewType) ||
          ThorgViewTypes.isThorgViewType((tab.input as any).webview?.viewType));

      if (isThorgWebview) {
        continue;
      }

      // Keep dirty (unsaved) tabs open
      if (tab.isDirty) {
        continue;
      }

      // Check file-based tabs (Text and Notebooks)
      if (
        tab.input instanceof vscode.TabInputText ||
        (typeof vscode.TabInputNotebook !== 'undefined' && tab.input instanceof vscode.TabInputNotebook)
      ) {
        const uri = (tab.input as { uri: vscode.Uri }).uri;

        // Only consider file URIs and check if they are NOT in git's modified list
        if (uri.scheme === 'file' && !modifiedFilesSet.has(StringPathUtil.normalizePath(uri.fsPath))) {
          tabsToClose.push(tab);
        }
      }
    }

    if (tabsToClose.length > 0) {
      await vscode.window.tabGroups.close(tabsToClose);
    }
  }

  func(): Promise<void> {
    return this.execute();
  }
}
