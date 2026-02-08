import {
  AbsolutePath,
  CommandId,
  DocNoteIdV2,
  EditorState,
  IncorrectUserActionError,
  Note,
  NoteId,
  NoteIdWithPath,
  ThorgAwareEditorState,
  ThorgBaseError,
  ThorgClientProvider,
  Val,
  ValError,
  ValType,
} from '@thorg/core-shared';
import vscode from 'vscode';
import { NoteIdFinder, UserMessageBuilder } from '@thorg/core';

export class EditorStateVSC implements EditorState {
  getPathOfCurrentFocusedNote(): string | null {
    const activeEditor = vscode.window.activeTextEditor;

    if (activeEditor && activeEditor.document) {
      return activeEditor.document.uri.fsPath;
    } else {
      return null;
    }
  }
}

export class ThorgAwareEditorStateVSC implements ThorgAwareEditorState {
  constructor(
    private readonly editorState: EditorState,
    private readonly thorgClientProvider: ThorgClientProvider,
    private readonly userMessageBuilder: UserMessageBuilder,
    private readonly noteIdFinder: NoteIdFinder
  ) {}

  /**
   * Returns NoteId if we are able to select note id successfully.
   *
   * Null if nothing is selected.
   *  */
  async getCurrentFocusedNoteIdOrNull(): Promise<NoteIdWithPath | null> {
    const path = this.editorState.getPathOfCurrentFocusedNote();

    let response = await this.noteIdFinder.getNoteIdOrNullForPath(path);

    if (response.id === null) {
      return null;
    } else {
      return {
        noteId: response.id as NoteId,
        path: path as AbsolutePath,
      };
    }
  }

  async getCurrentFocusedNoteForCommandThatRequiresIt(
    commandId: CommandId,
    docNoteIdV2s: DocNoteIdV2[]
  ): Promise<Note> {
    const path = this.editorState.getPathOfCurrentFocusedNote();

    if (!path) {
      throw new IncorrectUserActionError({
        message: `user attempted to use command=[${commandId}] that requires note open without note open`,
        userMessage: this.userMessageBuilder.withDocNotes(
          'You need to have a note open to use this command. Please open a note first.',
          docNoteIdV2s
        ),
      });
    }

    return await this.getNoteForPathOrThrow(path, commandId);
  }

  private async getNoteForPathOrThrow(path: string, commandId: CommandId) {
    try {
      return await this.thorgClientProvider.getClientOrThrow().getNoteByPath({
        notePath: path,
      });
    } catch (err) {
      throw new ThorgBaseError({
        message: `Note not found for path. Command: ${commandId}`,
        values: [new Val(path, ValType.PATH_STR), new ValError(err)],
        userMessage: this.userMessageBuilder.withoutDocNotes('Note not on server.'),
      });
    }
  }
}
