import * as vscode from 'vscode';
import {
  AsgardQuickPick,
  AsgardQuickPickChoice,
  AsgardQuickPickConfig,
} from '@thorg/core-shared';

/**
 * Internal VSCode QuickPickItem that wraps AsgardQuickPickChoice.
 *
 * We maintain a reference to the original choice so we can return it
 * upon selection without losing the data payload.
 */
interface AsgardQuickPickItemVSC<TData> extends vscode.QuickPickItem {
  /**
   * Reference to the original choice object
   */
  choice: AsgardQuickPickChoice<TData>;
}

/**
 * VSCode implementation of AsgardQuickPick.
 *
 * This wraps VSCode's QuickPick API to provide a VSCode-agnostic interface
 * for simple choice selection.
 *
 * Lifecycle:
 * - Created via AsgardQuickPickFactoryVSC.create()
 * - Can be reused for multiple show() calls
 * - Must be disposed when done to clean up resources
 *
 * Key differences from ThorgQuickPick:
 * - Generic data payload support via TData
 * - Designed for static choice lists (not dynamic search)
 * - Enables VSCode filtering (matchOnDetail/Description = true)
 * - Promise-based API for simpler usage
 */
export class AsgardQuickPickVSC<TData> implements AsgardQuickPick<TData> {
  private readonly quickPick: vscode.QuickPick<AsgardQuickPickItemVSC<TData>>;

  constructor(config: AsgardQuickPickConfig) {
    this.quickPick = vscode.window.createQuickPick<AsgardQuickPickItemVSC<TData>>();

    // Apply user configuration
    this.quickPick.title = config.title;
    this.quickPick.placeholder = config.placeholder ?? '';
    this.quickPick.ignoreFocusOut = config.ignoreFocusOut ?? true;

    // Set VSCode-specific defaults for good UX
    this.quickPick.canSelectMany = false;
    this.quickPick.matchOnDescription = true;
    this.quickPick.matchOnDetail = true;

    // sortByLabel is not in official VSCode types but is supported since 2020
    // See: https://github.com/microsoft/vscode/issues/73904#issuecomment-680298036
    // We disable it to maintain the order provided by the caller
    (this.quickPick as any).sortByLabel = false;
  }

  async show(choices: Array<AsgardQuickPickChoice<TData>>): Promise<AsgardQuickPickChoice<TData> | null> {
    // Convert our choice format to VSCode's QuickPickItem format
    const items = this.convertChoicesToItems(choices);
    this.quickPick.items = items;

    // Set initially picked item as active if specified
    const pickedItem = items.find((item) => item.choice.picked);
    if (pickedItem) {
      this.quickPick.activeItems = [pickedItem];
    }

    // Return a Promise that resolves when user selects or dismisses
    // NOTE: Event handlers are registered fresh for each show() call,
    // allowing this instance to be reused multiple times
    return new Promise<AsgardQuickPickChoice<TData> | null>((resolve) => {
      const disposables: vscode.Disposable[] = [];

      // User pressed Enter on a selection
      disposables.push(
        this.quickPick.onDidAccept(() => {
          const selected = this.quickPick.selectedItems[0];
          this.cleanup(disposables);
          // Return the original choice object (with data payload intact)
          resolve(selected ? selected.choice : null);
        })
      );

      // User dismissed (Esc, focus lost, etc.)
      disposables.push(
        this.quickPick.onDidHide(() => {
          this.cleanup(disposables);
          resolve(null);
        })
      );

      // Show the QuickPick
      this.quickPick.show();
    });
  }

  /**
   * Dispose of the QuickPick and all resources.
   * Always call this in a finally block when you're done using the instance.
   */
  dispose(): void {
    this.quickPick.dispose();
  }

  /**
   * Convert AsgardQuickPickChoice to VSCode QuickPickItem format
   */
  private convertChoicesToItems(
    choices: Array<AsgardQuickPickChoice<TData>>
  ): Array<AsgardQuickPickItemVSC<TData>> {
    return choices.map((choice) => ({
      label: choice.label,
      description: choice.description,
      detail: choice.detail,
      picked: choice.picked,
      // Keep reference to original choice for data payload
      choice: choice,
      // alwaysShow: false allows VSCode to filter items based on user input
      alwaysShow: false,
    }));
  }

  /**
   * Clean up event handlers and hide the QuickPick
   */
  private cleanup(disposables: vscode.Disposable[]): void {
    this.quickPick.hide();
    disposables.forEach((d) => d.dispose());
  }
}
