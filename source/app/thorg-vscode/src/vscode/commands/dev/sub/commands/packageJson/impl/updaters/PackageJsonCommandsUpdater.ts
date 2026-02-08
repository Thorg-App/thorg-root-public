import * as vscode from 'vscode';
import {
  NamedCommand,
  ServerIndependentCommandFactory,
  ServerDependentCommandFactory,
  PreInitializerServerIndependentCommandFactory,
} from '../../../../../../../startup';
import { CommandTitleGenerator } from '../../../../../../../../scripts/CommandTitleGenerator';
import { createDependencyMocks } from '../../../../../../../../scripts/mocks/dependency-mocks';
import { SectionKeyMaker, ThorgCoreConstants } from '@thorg/core';
import { PredefinedTimeFilterStringUtil } from '@thorg/core-shared';
import { CommandIdFactory } from '../../../../../../../startup';

/**
 * Updates package.json commands section with all registered commands.
 *
 * Extracts command generation logic from UpdatePackageCommandsCommand.
 */
export class PackageJsonCommandsUpdater {
  private readonly predefinedTimeFilterStringUtil: PredefinedTimeFilterStringUtil;
  private readonly commandIdFactory: CommandIdFactory;

  private readonly sectionKeyMaker = new SectionKeyMaker(
    ThorgCoreConstants.VSCode.ConfigV2.Sections.ThorgDeveloper.SectionKey
  );

  private readonly DEVELOPMENT_MODE_CONFIG_KEY = this.sectionKeyMaker.makeKey(
    ThorgCoreConstants.VSCode.ConfigV2.Sections.ThorgDeveloper.PreProperties.IsDevMode.UnresolvedKey
  );
  private readonly DEVELOPMENT_MODE_WHEN_CLAUSE = `config.${this.DEVELOPMENT_MODE_CONFIG_KEY}`;

  constructor() {
    this.predefinedTimeFilterStringUtil = new PredefinedTimeFilterStringUtil();
    this.commandIdFactory = new CommandIdFactory(this.predefinedTimeFilterStringUtil);
  }

  /**
   * Updates the commands and configuration sections of the given package.json object.
   *
   * @param packageJson The package.json object to update
   * @returns Object containing update status and messages for user interaction
   */
  async updateCommands(packageJson: any): Promise<{
    commandsChanged: boolean;
    menusChanged: boolean;
    removedCommands: string[];
    staleMenuEntries: any[];
    shouldProceed: (removedCommands: string[], staleMenuEntries: any[]) => Promise<boolean>;
  }> {
    const mocks = createDependencyMocks();

    const serverIndependentFactory = new ServerIndependentCommandFactory(
      mocks.context,
      mocks.outFactory,
      mocks.statusBar,
      mocks.userNotifierL1,
      mocks.vscodeGitUtil,
      mocks.combinedLogsCollector,
      mocks.notUnderSCMHomeDirectory,
      mocks.versionProvider,
      mocks.thorgActivationStartMillis
    );

    const serverDependentFactory = new ServerDependentCommandFactory(
      mocks.context,
      mocks.internalObjects,
      mocks.outFactory,
      mocks.userNotifier,
      mocks.userNotifierL1,
      mocks.errorProcessor,
      mocks.configurationManager,
      mocks.thorgClientProvider,
      mocks.versionProvider,
      mocks.quickPickFormatter,
      mocks.editorActions,
      mocks.editorState,
      mocks.userMessageFactory,
      mocks.thorgAwareEditorState,
      mocks.userMessageBuilder,
      this.predefinedTimeFilterStringUtil,
      this.commandIdFactory,
      mocks.thorgTabViewProvider,
      mocks.quickSearchTabCompletionHandler
    );

    const preInitFactory = new PreInitializerServerIndependentCommandFactory(
      mocks.outFactory,
      mocks.pendingWalkthroughFlagManager
    );

    const commands = [
      ...preInitFactory.getPreInitializerCommands(),
      ...serverIndependentFactory.getThorgServerIndependentCommands(),
      ...serverDependentFactory.getThorgServerDependentCommands(),
    ];

    const commandDefinitions = this.generateCommandDefinitions(commands);
    const menuDefinitions = this.generateMenuDefinitions(commands);

    commandDefinitions.sort((a, b) => a.command.localeCompare(b.command));
    menuDefinitions.sort((a, b) => a.command.localeCompare(b.command));

    const existingCommands = packageJson.contributes?.commands || [];
    const existingCommandIds = new Set<string>(existingCommands.map((cmd: any) => cmd.command as string));
    const newCommandIds = new Set(commandDefinitions.map((cmd) => cmd.command));
    const removedCommands = [...existingCommandIds].filter((id) => !newCommandIds.has(id));

    const existingMenuEntries = packageJson.contributes?.menus?.commandPalette || [];
    const newMenuCommandIds = new Set(menuDefinitions.map((menuDef) => menuDef.command));
    const staleMenuEntries = existingMenuEntries.filter((entry: any) => !newMenuCommandIds.has(entry.command));

    const shouldProceed = async (removedCommands: string[], staleMenuEntries: any[]): Promise<boolean> => {
      if (removedCommands.length > 0) {
        const message = `Found ${removedCommands.length} removed commands from package json removed cmds=[${removedCommands}]. Remove them?`;
        const choice = await vscode.window.showWarningMessage(message, 'Yes', 'No');
        if (choice !== 'Yes') {
          return false;
        }
      }

      if (staleMenuEntries.length > 0) {
        const staleCommands = staleMenuEntries.map((entry: any) => entry.command);
        const message = `Found ${staleMenuEntries.length} stale menu entries: ${staleCommands.join(', ')}. Remove them?`;
        const choice = await vscode.window.showWarningMessage(message, 'Yes', 'No');
        if (choice !== 'Yes') {
          return false;
        }
      }

      return true;
    };

    const commandsChanged = JSON.stringify(existingCommands) !== JSON.stringify(commandDefinitions);
    const menusChanged = JSON.stringify(existingMenuEntries) !== JSON.stringify(menuDefinitions);

    if (commandsChanged || menusChanged) {
      if (!packageJson.contributes) {
        packageJson.contributes = {};
      }

      // Add configuration for development mode
      if (!packageJson.contributes.configuration) {
        packageJson.contributes.configuration = {};
      }
      if (!packageJson.contributes.configuration.title) {
        packageJson.contributes.configuration.title = 'Thorg';
      }
      if (!packageJson.contributes.configuration.properties) {
        packageJson.contributes.configuration.properties = {};
      }

      packageJson.contributes.configuration.properties[this.DEVELOPMENT_MODE_CONFIG_KEY] = {
        type: 'boolean',
        default: false,
        description: 'Enable development commands for Thorg contributors',
      };

      packageJson.contributes.commands = commandDefinitions;

      if (!packageJson.contributes.menus) {
        packageJson.contributes.menus = {};
      }
      packageJson.contributes.menus.commandPalette = menuDefinitions;
    }

    return {
      commandsChanged,
      menusChanged,
      removedCommands,
      staleMenuEntries,
      shouldProceed,
    };
  }

  private generateCommandDefinitions(commands: NamedCommand[]) {
    const titleGenerator = new CommandTitleGenerator(this.predefinedTimeFilterStringUtil, this.commandIdFactory);

    return commands.map((command) => ({
      command: command.id,
      title: titleGenerator.generateTitle(command.id),
    }));
  }

  private generateMenuDefinitions(commands: NamedCommand[]) {
    return commands
      .filter((command) => command.isDevOnly)
      .map((command) => ({
        command: command.id,
        when: this.DEVELOPMENT_MODE_WHEN_CLAUSE,
      }));
  }
}
