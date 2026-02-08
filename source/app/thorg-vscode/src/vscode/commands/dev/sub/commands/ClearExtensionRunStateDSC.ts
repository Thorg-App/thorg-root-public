import * as vscode from 'vscode';
import { DevSubCommand } from '../DevSubCommand';
import { ExtensionRunManagerVSC } from '../../../../startup/ExtensionRunInfo/ExtensionRunManagerVSC';

/**
 * Dev command to clear the extension run state (globalState).
 *
 * This allows testing first-run behavior like the walkthrough auto-open.
 * After running this command and reloading the extension, it will behave
 * as if it's a fresh install.
 */
export class ClearExtensionRunStateDSC implements DevSubCommand {
  constructor(private readonly context: vscode.ExtensionContext) {}

  get uniqueName(): string {
    return 'Clear Extension Run State';
  }

  get description(): string {
    return 'Clears first-run state to test walkthrough auto-open on next reload';
  }

  async func(): Promise<void> {
    const extensionRunManager = new ExtensionRunManagerVSC(this.context);
    await extensionRunManager.reset();
    vscode.window.showInformationMessage(
      'Extension run state cleared. Reload window to trigger first-run walkthrough.'
    );
  }
}
