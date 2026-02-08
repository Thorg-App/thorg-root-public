import * as vscode from 'vscode';
import { Out, OutFactory, Val, ValType } from '@thorg/core-shared';
import { ThorgQuickPick, isNoteItem } from '../../userIO';
import { QuickSearchTabCompletionHandler } from './QuickSearchTabCompletionHandler';

/**
 * Manages tab completion for a single QuickPick session.
 *
 * Handles:
 * - VSCode context activation (enables Tab keybinding)
 * - Tab completion event subscription
 * - Completion logic (updating search text to selected note name)
 * - Cleanup on QuickPick hide
 *
 * Create one instance per QuickPick session via {@link start}.
 */
export class QuickSearchTabCompletionSession {
  private readonly out: Out;
  private contextCleared = false;
  private tabCompletionDisposable: vscode.Disposable | undefined;

  private constructor(
    private readonly quickPick: ThorgQuickPick,
    private readonly handler: QuickSearchTabCompletionHandler,
    outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('QuickSearchTabCompletionSession');
  }

  /**
   * Starts a tab completion session for the given QuickPick.
   *
   * Sets the context to enable Tab keybinding, subscribes to tab events,
   * and registers cleanup on QuickPick hide.
   */
  static async start(
    quickPick: ThorgQuickPick,
    handler: QuickSearchTabCompletionHandler,
    outFactory: OutFactory
  ): Promise<QuickSearchTabCompletionSession> {
    const session = new QuickSearchTabCompletionSession(quickPick, handler, outFactory);
    await session.activate();
    return session;
  }

  private async activate(): Promise<void> {
    // Enable Tab keybinding by setting context
    await this.setContext(true);

    // Subscribe to tab completion events
    this.tabCompletionDisposable = this.handler.onTabComplete(() => {
      this.performTabCompletion();
    });

    // Register cleanup on hide
    this.quickPick.onDidHide(() => {
      this.cleanup();
    });
  }

  private async setContext(contextVal: boolean) {
     await vscode.commands.executeCommand('setContext', "thorg:quickSearchActive", contextVal);
  }

  private cleanup(): void {
    this.clearContext();
    this.tabCompletionDisposable?.dispose();
  }

  private clearContext(): void {
    if (!this.contextCleared) {
      this.contextCleared = true;
      // Fire-and-forget: cleanup is called from synchronous onDidHide callback
      void this.setContext(false);
    }
  }

  /**
   * Performs tab completion by updating QuickPick value to the active item's note name.
   *
   * ## How This Solves Both Issues:
   *
   * **Issue 1 (Two Tab Presses):** Fixed by removing `!inputFocus` from keybinding.
   * The command now fires on the FIRST Tab press, whether focus is on input or list.
   *
   * **Issue 2 (Can't Type After Completion):** Solved by VSCode's natural behavior.
   * When we set `this.quickPick.value = noteName`, it triggers the `onDidChangeValue` event.
   * The event handler (in QuickSearchProvider.showQuickSearchInputImpl()) performs a search
   * and updates the items array. During this search/refresh cycle, VSCode's QuickPick
   * automatically refocuses the input field, allowing the user to continue typing immediately.
   *
   * ## Key Implementation Detail:
   *
   * We do NOT need to programmatically manage focus because:
   * 1. VSCode's QuickPick API doesn't expose focus() method
   * 2. Setting value triggers onDidChangeValue event
   * 3. Event handler updates items (async search)
   * 4. During item refresh, VSCode refocuses input naturally
   * 5. This is VSCode's built-in behavior - we leverage it, not fight it
   *
   * ## Potential Race Condition:
   *
   * When Tab is pressed with input focused, TWO things happen:
   * - VSCode's default Tab behavior (move focus input → list)
   * - Our command fires (updates value)
   *
   * The command executes synchronously, updating value before VSCode's focus move completes.
   * The value update triggers item refresh, which refocuses input, overriding the focus move.
   * In practice, this race condition doesn't cause issues.
   *
   * If race condition is observed (focus stuck on list after completion):
   * - Add: `setTimeout(() => { this.quickPick.value = noteName; }, 10);`
   * - This lets VSCode's focus move complete first
   * - Then value change refocuses input
   *
   * @see QuickSearchProvider.showQuickSearchInputImpl() for onDidChangeValue handler
   */
  private performTabCompletion(): void {
    // No items - nothing to complete
    if (this.quickPick.items.length === 0) {
      this.out.debugNoWaiting('tab_completion_skipped_no_items');
      return;
    }

    // No active item (defensive - should not happen if items exist)
    const activeItem = this.quickPick.activeItems[0];
    if (!activeItem) {
      this.out.debugNoWaiting('tab_completion_skipped_no_active_item');
      return;
    }

    // Only allow tab completion for note items (not create-new items)
    if (!isNoteItem(activeItem)) {
      this.out.debugNoWaiting('tab_completion_skipped_not_note_item');
      return;
    }

    const noteName = activeItem.matched.preview.name;

    // Same value - skip redundant search
    if (this.quickPick.value === noteName) {
      this.out.debugNoWaiting(
        'tab_completion_skipped_same_value',
        new Val(noteName, ValType.NOTE_NAME, 'current_note_name')
      );
      return;
    }

    this.out.debugNoWaiting(
      'tab_completion_performed',
      new Val(this.quickPick.value, ValType.SEARCH_QUERY, 'previous_search_text'),
      new Val(noteName, ValType.NOTE_NAME, 'new_search_text')
    );

    // Update value - triggers onDidChangeValue which causes search/refresh
    // During refresh, VSCode automatically refocuses input field
    this.quickPick.value = noteName;
  }
}
