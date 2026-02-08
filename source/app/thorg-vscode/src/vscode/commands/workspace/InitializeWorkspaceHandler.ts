import * as vscode from 'vscode';
import {
  AsgardQuickConfirmationFactory,
  AsgardQuickInputExecutor,
  ConfirmationResult,
  Out,
  OutFactory,
  WorkspacePathProvider,
  AsgardFileNameValidator,
} from '@thorg/core-shared';
import {
  Directory,
  WorkspaceInitializer,
  RootMdAlreadyExistsError,
} from '@thorg/core';
import { PendingWalkthroughFlagManager } from '../../startup/walkthrough';

const MAX_DEFAULT_NAME_ITERATIONS = 100;
const DEFAULT_VAULT_NAME = 'notes';

/**
 * Handles user interaction flow for workspace initialization.
 *
 * Orchestrates:
 * 1. Checking for workspace folder
 * 2. Checking if already initialized
 * 3. Confirmation dialog
 * 4. Vault name prompt with validation
 * 5. Workspace initialization
 * 6. Modal confirmation with optional reload
 */
export class InitializeWorkspaceHandler {
  private readonly out: Out;
  private readonly fileNameValidator: AsgardFileNameValidator;

  constructor(
    private readonly workspacePathProvider: WorkspacePathProvider,
    private readonly confirmationFactory: AsgardQuickConfirmationFactory,
    private readonly quickInputExecutor: AsgardQuickInputExecutor,
    private readonly workspaceInitializer: WorkspaceInitializer,
    private readonly pendingWalkthroughFlagManager: PendingWalkthroughFlagManager,
    outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('InitializeWorkspaceHandler');
    this.fileNameValidator = new AsgardFileNameValidator();
  }

  async handleInitialize(): Promise<void> {
    this.out.infoNoWaiting('init_workspace_handler_started');

    // 0. Check for workspace folder
    const workspacePath = this.workspacePathProvider.getFirstWorkspaceFolderPath();
    if (!workspacePath) {
      this.out.infoNoWaiting('init_workspace_no_folder');
      await vscode.window.showWarningMessage(
        'No workspace folder is open. Please open a folder first.'
      );
      return;
    }

    const workspaceRoot = new Directory(workspacePath);

    // 1. Check if already initialized
    const configPath = workspaceRoot.resolve('.thorg/data/workspace_config.json');
    if (await configPath.existsAsync()) {
      this.out.infoNoWaiting('init_workspace_already_initialized');
      const selection = await vscode.window.showInformationMessage(
        'Workspace is already initialized.',
        'See Walkthrough'
      );
      if (selection === 'See Walkthrough') {
        await vscode.commands.executeCommand('thorg.walkthrough.open');
      }
      return;
    }

    // 2. Confirmation dialog
    const confirmed = await this.confirmationFactory.confirm({
      title: `Initialize [${workspacePath}] as Thorg Workspace?`,
      question: 'This will create a .thorg/ directory with workspace metadata.',
      confirmLabel: 'Initialize',
      declineLabel: 'Cancel',
    });

    if (confirmed !== ConfirmationResult.CONFIRMED) {
      this.out.infoNoWaiting('init_workspace_user_declined');
      return;
    }

    // 3. Vault name input with smart default and validation
    const defaultName = await this.getSmartDefaultVaultName(workspaceRoot);
    const inputResult = await this.quickInputExecutor.execute({
      title: 'Name your vault',
      prompt: 'A vault is a directory where your notes are stored.',
      defaultValue: defaultName,
      placeholder: DEFAULT_VAULT_NAME,
      validator: this.fileNameValidator,
    });

    if (inputResult.cancelled || !inputResult.value) {
      return; // User cancelled - no message needed (standard UX)
    }

    const vaultName = inputResult.value.trim();

    // 4. Initialize workspace
    try {
      await this.workspaceInitializer.initialize({
        startDirectory: workspaceRoot,
        vaultRelativePath: vaultName,
      });
    } catch (error) {
      if (error instanceof RootMdAlreadyExistsError) {
        const retry = await vscode.window.showErrorMessage(
          `Cannot initialize: root.md already exists at [${vaultName}/root.md].`,
          'Retry Init Workspace'
        );
        if (retry === 'Retry Init Workspace') {
          await vscode.commands.executeCommand('thorg.workspace.initialize');
        }
        return;
      }
      throw error;
    }

    // 4.5 Set flag for post-reload walkthrough
    await this.pendingWalkthroughFlagManager.setFlag();
    this.out.infoNoWaiting('init_workspace_pending_walkthrough_flag_set');

    // 5. Modal confirmation + reload ONLY on explicit click
    const result = await vscode.window.showInformationMessage(
      'Workspace initialized successfully! You must reload to complete setup.',
      { modal: true },
      'Reload Now'
    );

    // Only reload if user explicitly clicked the button
    if (result === 'Reload Now') {
      await vscode.commands.executeCommand('workbench.action.reloadWindow');
    }
    // If user dismissed without clicking, we don't reload - they can reload manually later
  }

  /**
   * Gets a smart default vault name, incrementing if "notes" already exists.
   * Returns "notes" if it doesn't exist, otherwise "notes2", "notes3", etc.
   */
  private async getSmartDefaultVaultName(workspaceRoot: Directory): Promise<string> {
    let name = DEFAULT_VAULT_NAME;
    let counter = 2;

    while (await workspaceRoot.resolveDirectory(name).exists()) {
      if (counter > MAX_DEFAULT_NAME_ITERATIONS) {
        // Extremely unlikely, but return a safe fallback
        return `${DEFAULT_VAULT_NAME}_${Date.now()}`;
      }
      name = `${DEFAULT_VAULT_NAME}${counter}`;
      counter++;
    }

    return name;
  }
}
