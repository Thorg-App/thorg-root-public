import * as vscode from 'vscode';
import { EditorState, Out, OutFactory, ValError, Disposable } from '@thorg/core-shared';
import { FocusWindowChangeHandler } from './FocusWindowChangeHandler/FocusWindowChangeHandler';

/**
 * Listens for VSCode window focus changes and notifies handler.
 * This tracks application-level focus changes (switching between VSCode and other applications)
 * as opposed to note-level focus changes within VSCode.
 *
 * **Resource Management:**
 * Implements Disposable for proper cleanup of VSCode event listeners.
 * Call dispose() to clean up when the extension is deactivated.
 *
 * @AnchorPoint("anchor_point.fsz1ujy0640oqb68ktl7p4g")
 */
export class FocusWindowChangeListener implements Disposable {
  private readonly out: Out;
  private readonly windowStateChangeSubscription: vscode.Disposable;

  constructor(
    private readonly editorState: EditorState,
    // For now, we just have a single handler use case. Hence, keeping it simple and just have
    // a single handler, if we have more use cases the handler should become a collection
    // of handlers to be managed by this listener.
    private readonly handler: FocusWindowChangeHandler,
    outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('FocusWindowChangeListener');

    // Set up the window state change listener
    this.windowStateChangeSubscription = vscode.window.onDidChangeWindowState(
      this.handleWindowStateChange.bind(this)
    );
  }

  /**
   * Handle VSCode window state changes (focus/unfocus of entire window)
   */
  private async handleWindowStateChange(windowState: vscode.WindowState): Promise<void> {
    try {
      // Get the currently focused note path (if any)
      const notePath = this.editorState.getPathOfCurrentFocusedNote();

      const isFocused = windowState.focused;

      this.handler.handleWindowFocusChange(notePath, isFocused);
    } catch (error) {
      this.out.errorNoWaiting('Error handling window state change', new ValError(error));
    }
  }

  /**
   * Clean up resources
   */
  dispose(): void {
    this.windowStateChangeSubscription.dispose();
  }
}
