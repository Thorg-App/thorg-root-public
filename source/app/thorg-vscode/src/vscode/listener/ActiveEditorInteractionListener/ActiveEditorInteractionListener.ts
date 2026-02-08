import * as vscode from 'vscode';
import { Out, OutFactory, Disposable, ThorgClientProvider } from '@thorg/core-shared';
import { ActiveEditorInteractionEventHandler, ThorgActiveEditorInteractionEventHandler } from './handler';

/**
 * Listens for user interactions within ALL active editors.
 *
 * Monitors ongoing user activity like
 * - typing,
 * - cursor movement,
 * - and scrolling within all files.
 *
 * Complements FocusNoteChangeListener by handling interactions within
 * the same note, while FocusNoteChangeListener handles note-to-note changes.
 * However, this is NOT note specific it will pick up changes across ALL files.
 *
 * **Monitored Interactions:**
 * - Text editor selection changes (typing, deleting, cursor movement)
 * - Visible ranges changes (scrolling, reading behavior)
 *
 * **Resource Management:**
 * Implements Disposable for proper cleanup of VSCode event listeners.
 * Call dispose() when the extension is deactivated.
 */
export class ActiveEditorInteractionListener implements Disposable {
  private readonly out: Out;
  private readonly eventSubscriptions: vscode.Disposable[] = [];
  private readonly interactionHandler: ActiveEditorInteractionEventHandler;

  /**
   * Creates a new ActiveEditorInteractionListener that monitors user interactions within notes.
   */
  constructor(thorgClientProvider: ThorgClientProvider, outFactory: OutFactory) {
    this.out = outFactory.getOutForClass('ActiveEditorInteractionListener');

    this.interactionHandler = new ThorgActiveEditorInteractionEventHandler(thorgClientProvider, outFactory);

    this.setupEventListeners();
  }

  private setupEventListeners(): void {
    const selectionChangeSubscription =
      vscode.window.onDidChangeTextEditorSelection((event) => {
        this.handleSelectionChange(event);
      });

    const visibleRangesChangeSubscription =
      vscode.window.onDidChangeTextEditorVisibleRanges((event) => {
        this.handleVisibleRangesChange(event);
      });

    this.eventSubscriptions.push(selectionChangeSubscription);
    this.eventSubscriptions.push(visibleRangesChangeSubscription);
  }

  private handleSelectionChange(event: vscode.TextEditorSelectionChangeEvent): void {
    if (event.textEditor !== vscode.window.activeTextEditor) {
      return;
    }
    this.interactionHandler.handleInteraction(event.textEditor).catch((error) => {
      this.out.errorNoWaiting('Error handling selection change event', error);
    });
  }

  private handleVisibleRangesChange(event: vscode.TextEditorVisibleRangesChangeEvent): void {
    if (event.textEditor !== vscode.window.activeTextEditor) {
      return;
    }
    this.interactionHandler.handleInteraction(event.textEditor).catch((error) => {
      this.out.errorNoWaiting('Error handling visible ranges change event', error);
    });
  }

  /**
   * Disposes of all VSCode event subscriptions and cleans up resources.
   *
   * This method should be called when the extension is deactivated to prevent
   * memory leaks and ensure proper cleanup of event listeners.
   */
  dispose(): void {
    this.eventSubscriptions.forEach((subscription) => subscription.dispose());
    this.eventSubscriptions.length = 0;
  }
}
