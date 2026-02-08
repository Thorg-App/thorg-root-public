import * as vscode from 'vscode';
import { Out, OutFactory, Disposable, ValError } from '@thorg/core-shared';
import { ActiveMarkdownNativeEditorChangeHandler } from './ActiveMarkdownNativeEditorChangeHandler';

/** Debounce delay in milliseconds before sending change to server. */
export const DEBOUNCE_DELAY_MS = 300;

/** Pending change data waiting to be flushed. */
interface PendingChange {
  filePath: string;
  content: string;
  timestampMillis: number;
}

/**
 * Listens for document changes in the native VSCode markdown editor
 * and sends debounced updates to the server.
 *
 * **Debouncing:** Changes are buffered for 300ms before sending.
 * Rapid consecutive changes reset the timer, sending only the latest.
 *
 * **Flush-on-switch:** When the active editor changes, any pending
 * change is immediately flushed to ensure no updates are lost.
 *
 * **Filtering:** Only processes `.md` files in the active editor.
 * Changes to non-markdown files or background editors are ignored.
 *
 * **Resource Management:**
 * Implements Disposable for proper cleanup of VSCode event listeners.
 * Call dispose() when the extension is deactivated.
 */
export class ActiveMarkdownNativeEditorChangeListener implements Disposable {
  private readonly out: Out;
  private readonly eventSubscriptions: vscode.Disposable[] = [];

  private debounceTimer: ReturnType<typeof setTimeout> | null = null;
  private pendingChange: PendingChange | null = null;

  constructor(
    private readonly handler: ActiveMarkdownNativeEditorChangeHandler,
    outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('ActiveMarkdownNativeEditorChangeListener');

    this.setupEventListeners();
  }

  private setupEventListeners(): void {
    // Listen for document content changes
    const documentChangeSubscription = vscode.workspace.onDidChangeTextDocument(
      (event) => this.handleDocumentChange(event)
    );

    // Listen for active editor changes (for flush-on-switch)
    const editorChangeSubscription = vscode.window.onDidChangeActiveTextEditor(
      () => this.handleActiveEditorChange()
    );

    this.eventSubscriptions.push(documentChangeSubscription);
    this.eventSubscriptions.push(editorChangeSubscription);
  }

  private handleDocumentChange(event: vscode.TextDocumentChangeEvent): void {
    // Only process if document belongs to active editor
    const activeEditor = vscode.window.activeTextEditor;
    if (!activeEditor || activeEditor.document !== event.document) {
      return;
    }

    // Only process markdown files
    if (!this.isMarkdownFile(event.document)) {
      return;
    }

    // Schedule the change with debouncing
    this.scheduleChange(
      event.document.uri.fsPath,
      event.document.getText(),
      Date.now()
    );
  }

  private handleActiveEditorChange(): void {
    // Flush pending change when switching editors
    this.flushPendingChange();
  }

  private isMarkdownFile(document: vscode.TextDocument): boolean {
    return document.uri.fsPath.endsWith('.md');
  }

  private scheduleChange(filePath: string, content: string, timestampMillis: number): void {
    // Store the pending change
    this.pendingChange = { filePath, content, timestampMillis };

    // Reset debounce timer
    if (this.debounceTimer) {
      clearTimeout(this.debounceTimer);
    }

    // Schedule flush after debounce delay
    this.debounceTimer = setTimeout(() => this.flushPendingChange(), DEBOUNCE_DELAY_MS);
  }

  private flushPendingChange(): void {
    // Clear the timer
    if (this.debounceTimer) {
      clearTimeout(this.debounceTimer);
      this.debounceTimer = null;
    }

    // Nothing to flush
    if (!this.pendingChange) {
      return;
    }

    // Extract and clear pending change
    const change = this.pendingChange;
    this.pendingChange = null;

    // Send to handler (fire-and-forget)
    this.handler
      .handleChange(change.filePath, change.content, change.timestampMillis)
      .catch((error) => {
        this.out.errorNoWaiting('handler_error', new ValError(error));
      });
  }

  /**
   * Disposes of all VSCode event subscriptions and cleans up resources.
   *
   * Flushes any pending change before cleanup to ensure no updates are lost.
   */
  dispose(): void {
    // Flush any pending change
    this.flushPendingChange();

    // Dispose all event subscriptions
    this.eventSubscriptions.forEach((subscription) => subscription.dispose());
    this.eventSubscriptions.length = 0;

    // Dispose handler
    this.handler.dispose();
  }
}
