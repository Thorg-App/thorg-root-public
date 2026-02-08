import * as vscode from 'vscode';
import { DevSubCommand } from '../DevSubCommand';
import { ExtensionRunManagerVSC } from '../../../../startup/ExtensionRunInfo/ExtensionRunManagerVSC';
import { EulaAcceptanceManagerVSC } from '../../../../userIO/eula/EulaAcceptanceManagerVSC';
import { ThorgCoreConstants } from '@thorg/core';

const STARTUP_SECTION = ThorgCoreConstants.VSCode.ConfigV2.Sections.StartupSetup;

/**
 * Dev command to clear ALL Thorg-related saved data.
 *
 * This includes:
 * - Extension run state (globalState) - triggers first-run walkthrough
 * - EULA acceptance (globalState) - triggers EULA acceptance flow
 * - Startup setup config (workspace config) - triggers initial setup wizard
 *   - thorgUsername
 *   - machineName
 *   - javaExecutablePath
 *
 * After running this command and reloading the extension, the user will
 * experience a complete fresh onboarding flow as if the extension was
 * just installed.
 */
export class ClearAllSavedDataDSC implements DevSubCommand {
  constructor(private readonly context: vscode.ExtensionContext) {}

  get uniqueName(): string {
    return 'Clear All Saved Data';
  }

  get description(): string {
    return 'Clears ALL Thorg data (EULA, username, machine name, java path, run state) for fresh onboarding';
  }

  async func(): Promise<void> {
    // Clear extension run state
    const extensionRunManager = new ExtensionRunManagerVSC(this.context);
    await extensionRunManager.reset();

    // Clear EULA acceptance
    const eulaAcceptanceManager = new EulaAcceptanceManagerVSC(this.context);
    await eulaAcceptanceManager.reset();

    // Clear startup setup configuration values
    await this.clearStartupSetupConfig();

    vscode.window.showInformationMessage(
      'All Thorg saved data cleared. Reload window to experience fresh onboarding.'
    );
  }

  /**
   * Clears all startup setup configuration values by setting them to undefined.
   *
   * This removes user-set values for:
   * - thorgUsername
   * - machineName
   * - javaExecutablePath
   */
  private async clearStartupSetupConfig(): Promise<void> {
    const config = vscode.workspace.getConfiguration(STARTUP_SECTION.SectionKey);
    const target = vscode.ConfigurationTarget.Global;

    // Clear each configuration value by setting to undefined
    await config.update(STARTUP_SECTION.PreProperties.ThorgUsername.UnresolvedKey, undefined, target);
    await config.update(STARTUP_SECTION.PreProperties.MachineName.UnresolvedKey, undefined, target);
    await config.update(STARTUP_SECTION.PreProperties.JavaExecutablePath.UnresolvedKey, undefined, target);
  }
}
