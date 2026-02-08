import * as fs from 'fs/promises';
import * as path from 'path';
import * as vscode from 'vscode';
import { EnvUtil } from '@thorg/core';
import { PackageJsonConfigurationUpdater } from './updaters/PackageJsonConfigurationUpdater';
import { PackageJsonCommandsUpdater } from './updaters/PackageJsonCommandsUpdater';

/**
 * Main orchestrator for updating package.json with both configuration and commands.
 *
 * Combines the functionality of both PackageJsonConfigurationUpdater and PackageJsonCommandsUpdater
 * while providing unified caching and user feedback.
 */
export class PackageJsonUpdater {
  private readonly configurationUpdater = new PackageJsonConfigurationUpdater();
  private readonly commandsUpdater = new PackageJsonCommandsUpdater();

  async updatePackageJson(): Promise<void> {
    const sourceRoot = EnvUtil.envOrNull('THORG_VSCODE_ROOT');
    if (!sourceRoot) {
      vscode.window.showErrorMessage(
        `Environment variable THORG_VSCODE_ROOT is not set. Please set it to the root of your Thorg VSCode extension.`
      );
      return;
    }

    const packageJsonPath = path.join(sourceRoot, 'package.json');

    // Cache initial content
    const initialContent = await fs.readFile(packageJsonPath, 'utf8');
    const packageJson = JSON.parse(initialContent);

    // Update configuration
    const configurationChanged = this.configurationUpdater.updateConfiguration(packageJson);

    // Update commands (this might require user interaction)
    const commandsResult = await this.commandsUpdater.updateCommands(packageJson);

    // Check if user wants to proceed with removals
    if (commandsResult.removedCommands.length > 0 || commandsResult.staleMenuEntries.length > 0) {
      const shouldProceed = await commandsResult.shouldProceed(
        commandsResult.removedCommands,
        commandsResult.staleMenuEntries
      );

      if (!shouldProceed) {
        vscode.window.showInformationMessage('Aborted package.json update.');
        return;
      }
    }

    // Write the updated package.json
    const finalContent = JSON.stringify(packageJson, null, 2) + '\n';
    await fs.writeFile(packageJsonPath, finalContent);

    // Display summary of changes
    const changes: string[] = [];

    if (configurationChanged) {
      changes.push('configuration');
    }

    if (commandsResult.commandsChanged) {
      changes.push('commands');
    }

    if (commandsResult.menusChanged) {
      changes.push('menus');
    }

    const wasModified = initialContent !== finalContent;

    if (wasModified) {
      const changesStr = changes.length > 0 ? ` (${changes.join(', ')})` : '';
      vscode.window.showInformationMessage(`✅ Package.json was modified${changesStr}`);
    } else {
      vscode.window.showInformationMessage('✅ Package.json was NOT modified - already up to date');
    }
  }
}
