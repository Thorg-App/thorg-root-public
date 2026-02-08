import * as vscode from 'vscode';
import {
  EditorState,
  Out,
  OutFactory,
  ValError,
  Disposable,
} from '@thorg/core-shared';
import { FocusNoteChangeHandler } from './FocusNoteChangeHandler';

/**
 * Listens for focus changes in VSCode text editors and notifies registered
 * {@link FocusNoteChangeHandler} of the changes.
 *
 * Gets the path of the focused note without fetching note ID from server.
 *
 * **Resource Management:**
 * Implements Disposable for proper cleanup of VSCode event listeners.
 * Call dispose() to clean up when the extension is deactivated.
 */
export class FocusNoteChangeListener implements Disposable {
  private readonly out: Out;
  private readonly editorChangeSubscription: vscode.Disposable;

  private readonly handlers: Set<FocusNoteChangeHandler> = new Set();

  constructor(
    private readonly editorState: EditorState,
    outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('FocusNoteChangeListener');

    // Set up the editor change listener
    this.editorChangeSubscription = vscode.window.onDidChangeActiveTextEditor(
      this.handleActiveEditorChange.bind(this)
    );

    // Send initial focus state
    this.handleActiveEditorChange(vscode.window.activeTextEditor).catch((error) => {
      this.out.errorNoWaiting('Error sending initial focus state', new ValError(error));
    });
  }

  registerHandler(handler: FocusNoteChangeHandler) {
    this.handlers.add(handler);

    // Send current focus state.
    this.triggerActiveEditorChange();
  }

  unregisterHandler(handler: FocusNoteChangeHandler): void {
    this.handlers.delete(handler);
  }

  private triggerActiveEditorChange() {
    this.handleActiveEditorChange(vscode.window.activeTextEditor).catch((error) => {
      this.out.errorNoWaiting('Error sending focus state to newly registered webview', new ValError(error));
    });
  }

  /**
   * Handle VSCode active text editor changes
   */
  private async handleActiveEditorChange(editor: vscode.TextEditor | undefined): Promise<void> {
    try {
      const notePath = this.editorState.getPathOfCurrentFocusedNote();

      this.sendToAllHandlers(notePath);
    } catch (error) {
      this.out.errorNoWaiting('Error handling active editor change', new ValError(error));
    }
  }

  /**
   * Clean up resources
   */
  dispose(): void {
    this.editorChangeSubscription.dispose();
    this.handlers.clear();
  }

  private sendToAllHandlers(notePath: string | null) {
    this.handlers.forEach(async (handler) => {
      try {
        await handler.handleFocusChange(notePath);
      } catch (e: any) {
        this.out.errorNoWaiting(`Handler=[${handler.handlerName}] failed`, new ValError(e));
      }
    });
  }
}
