import * as vscode from 'vscode';
import { DevSubCommand } from '../DevSubCommand';

/**
 * Example development subcommand demonstrating the dev subcommand system.
 */
export class ExampleDevSubCommand implements DevSubCommand {
  get uniqueName(): string {
    return 'Example Dev Command';
  }

  get description(): string {
    return 'Demonstrates the dev subcommand system with a simple message';
  }

  async func(): Promise<void> {
    vscode.window.showInformationMessage('Hello from Example Dev Subcommand!');
  }
}
