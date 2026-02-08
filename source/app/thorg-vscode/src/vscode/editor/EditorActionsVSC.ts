import {
  EditorActions,
  ExistingNoteForNavigation,
  MatchedNotePreview,
  Note,
  OutFactory,
} from '@thorg/core-shared';
import { NoteUtil } from '@thorg/core';
import * as vscode from 'vscode';

/**
 * Class responsible for providing typical utility methods
 * that are related to the editor view. */
export class EditorActionsVSC implements EditorActions {
  constructor(outFactory: OutFactory) {}

  openNoteInEditor(notePreview: MatchedNotePreview) {
    this.openFilePathInVSCode(NoteUtil.getFilePath(notePreview));
  }

  openNote(note: Note): void {
    this.openFilePathInVSCode(NoteUtil.getFilePathFromNote(note));
  }

  openExistingNote(existingNote: ExistingNoteForNavigation): void {
    this.openFilePathInVSCode(NoteUtil.getFilePathFromExistingNote(existingNote));
  }

  private async openFilePathInVSCode(filePath: string) {
    const document = await vscode.workspace.openTextDocument(filePath);
    await vscode.window.showTextDocument(document);
  }
}
