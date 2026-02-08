import vscode from 'vscode';
import { DevSubCommand } from '../DevSubCommand';
import { ThorgPanelView } from '../../../../webview';
import { UserNotifierL0 } from '@thorg/core-shared';

export class ShowReactPanelDevSubCommand implements DevSubCommand {
  constructor(
    private readonly context: vscode.ExtensionContext,
    private readonly userNotifierL0: UserNotifierL0
  ) {}

  get uniqueName(): string {
    return 'Show Thorg React View as Panel';
  }

  get description(): string {
    return 'Shows a React panel in the VSCode webview';
  }

  async func(): Promise<void> {
    if (ThorgPanelView.wasRegistered()) {
      // Use VSCode's built-in command to focus the registered view
      await vscode.commands.executeCommand('thorgPanelView.focus');
    } else {
      await this.userNotifierL0.showWarningMessageRaw('Thorg Panel View was not registered yet.');
    }
  }
}
