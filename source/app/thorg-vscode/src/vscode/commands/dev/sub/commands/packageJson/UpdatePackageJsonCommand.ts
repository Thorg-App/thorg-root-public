import * as vscode from 'vscode';
import { DevSubCommand } from '../../DevSubCommand';
import { PackageJsonUpdater } from './impl/PackageJsonUpdater';

/**
 * [UpdatePackageJsonCommand: Dev command for package.json modification](thorg://notes/bia5g2jeczse23on92ndk80)
 *
 * Unified command to update package.json with both configuration and commands.
 *
 * Replaces both UpdatePackageJsonConfigurationCommand and UpdatePackageCommandsCommand
 * with a single command that handles all package.json updates.
 *
 * @AnchorPoint("anchor_point.dGRalUiCH1GQe2b25o7u6qLg")
 */
export class UpdatePackageJsonCommand implements DevSubCommand {
  get uniqueName(): string {
    return 'Update package.json';
  }

  get description(): string {
    return 'Updates package.json with configuration and commands from TypeScript definitions';
  }

  async func(): Promise<void> {
    try {
      vscode.window.showInformationMessage('Updating package.json...');

      const updater = new PackageJsonUpdater();
      await updater.updatePackageJson();
    } catch (error) {
      vscode.window.showErrorMessage(
        `Failed to update package.json: ${error instanceof Error ? error.message : String(error)}`
      );
    }
  }
}
