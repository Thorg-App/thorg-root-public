import * as vscode from 'vscode';
import { NamedCommand } from '../../startup';

/**
 * Command to open the Thorg Getting Started walkthrough.
 *
 * ID: thorg.walkthrough.open
 *
 * Opens the built-in VSCode Getting Started page with the Thorg walkthrough selected.
 * This command is server-independent and can be executed at any time.
 *
 * @AnchorPoint("anchor_point.walkthrough.OpenWalkthroughCommand")
 */
export class OpenWalkthroughCommand implements NamedCommand {
  /**
   * The full walkthrough ID used by VSCode.
   * Format: {publisher}.{extensionName}#{walkthroughId}
   * See: https://www.eliostruyf.com/open-vscode-extension-walkthrough-command/
   */
  static readonly WALKTHROUGH_ID = 'thorg.thorg-vscode#thorg.walkthrough.gettingStarted';

  get id(): string {
    return 'thorg.walkthrough.open';
  }

  async func(): Promise<void> {
    await vscode.commands.executeCommand(
      'workbench.action.openWalkthrough',
      OpenWalkthroughCommand.WALKTHROUGH_ID,
      false // false = don't open to side
    );
  }
}
