import { DevSubCommand } from "../DevSubCommand";
import vscode from "vscode";

export class InfoMessageWithMarkdown implements DevSubCommand {
  get uniqueName(): string {
    return 'InfoMessageWithMarkdown';
  }

  get description(): string {
    return 'Shows info message with Markdown';
  }

  async func(): Promise<void> {
    vscode.window.showInformationMessage(
      'This is **bold** and this is *italic*. Check [documentation](https://example.com)'
    );
  }
}