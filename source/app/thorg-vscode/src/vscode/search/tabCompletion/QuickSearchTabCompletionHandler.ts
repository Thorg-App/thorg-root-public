import * as vscode from 'vscode';
import { Out, OutFactory } from '@thorg/core-shared';

/**
 * Handles Tab key completion in QuickSearch dialogs.
 *
 * When Tab is pressed in a QuickSearch QuickPick, fires an event that
 * allows QuickSearchProvider to replace the search text with the currently
 * selected note name.
 */
export class QuickSearchTabCompletionHandler {
  private readonly emitter: vscode.EventEmitter<void>;
  private readonly out: Out;

  static readonly COMMAND_ID = 'thorg.search.quick.tabComplete';

  constructor(
    context: vscode.ExtensionContext,
    outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('QuickSearchTabCompletionHandler');
    this.emitter = new vscode.EventEmitter<void>();

    context.subscriptions.push(this.emitter);
    context.subscriptions.push(
      vscode.commands.registerCommand(
        QuickSearchTabCompletionHandler.COMMAND_ID,
        () => {
          this.out.debugNoWaiting('tab_completion_command_fired');
          this.emitter.fire();
        }
      )
    );
  }

  get onTabComplete(): vscode.Event<void> {
    return this.emitter.event;
  }
}
