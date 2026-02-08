import path from 'path';
import {
  AsgardQuickPick,
  AsgardQuickPickChoice,
  AsgardQuickPickFactory,
  AsgardQuickInputExecutor,
  FileOpener,
  Out,
  OutFactory,
  ThorgClientProvider,
  UserNotifierL0,
  VaultApiReply,
  WorkspacePathProvider,
  AsgardFileNameValidator,
  ValError,
  WaiterForKernelToSettle,
} from '@thorg/core-shared';
import { QuickPickLabelFormatter } from '@thorg/core';

const SETTLE_TIMEOUT_MS = 30_000;

/** Choice for the initial action picker */
interface RegistrationActionChoice {
  readonly id: 'existing' | 'create';
  readonly label: string;
  readonly description: string;
}

const REGISTRATION_ACTIONS: RegistrationActionChoice[] = [
  {
    id: 'existing',
    label: 'Add existing unregistered vault',
    description: 'Register an existing folder that has a root.md',
  },
  {
    id: 'create',
    label: 'Create new vault',
    description: 'Create a new vault folder in your workspace',
  },
];

/**
 * Handles vault registration flow.
 *
 * Orchestrates:
 * 1. Presenting action picker (existing vs create new)
 * 2. For existing: fetching vaults, showing picker, registering, opening root.md
 * 3. For new: prompting for name, creating vault, opening root.md
 * 4. Waiting for kernel to settle before showing completion
 */
export class RegisterVaultHandler {
  private readonly out: Out;
  private readonly fileNameValidator: AsgardFileNameValidator;

  constructor(
    private readonly thorgClientProvider: ThorgClientProvider,
    private readonly asgardQuickPickFactory: AsgardQuickPickFactory,
    private readonly asgardQuickInputExecutor: AsgardQuickInputExecutor,
    private readonly userNotifierL0: UserNotifierL0,
    private readonly fileOpener: FileOpener,
    private readonly workspacePathProvider: WorkspacePathProvider,
    private readonly labelFormatter: QuickPickLabelFormatter,
    private readonly waiterForKernelToSettle: WaiterForKernelToSettle,
    outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('RegisterVaultHandler');
    this.fileNameValidator = new AsgardFileNameValidator();
  }

  async handleRegisterVault(): Promise<void> {
    // Step 1: Show action picker
    const actionChoice = await this.showActionPicker();
    if (actionChoice === null) {
      // User cancelled - no message needed (standard UX)
      return;
    }

    // Step 2: Dispatch to appropriate handler
    if (actionChoice.id === 'existing') {
      await this.handleExistingVault();
    } else {
      await this.handleCreateNewVault();
    }
  }

  private async showActionPicker(): Promise<RegistrationActionChoice | null> {
    const picker: AsgardQuickPick<RegistrationActionChoice> =
      this.asgardQuickPickFactory.create<RegistrationActionChoice>({
        title: 'Register Vault',
        placeholder: 'Choose how to register a vault...',
      });

    const choices: Array<AsgardQuickPickChoice<RegistrationActionChoice>> = REGISTRATION_ACTIONS.map(
      (action) => ({
        label: action.label,
        description: action.description,
        data: action,
      })
    );

    try {
      const result = await picker.show(choices);
      return result ? result.data : null;
    } finally {
      picker.dispose();
    }
  }

  private async handleExistingVault(): Promise<void> {
    // Check workspace exists BEFORE calling server
    const workspacePath = this.workspacePathProvider.getFirstWorkspaceFolderPath();
    if (!workspacePath) {
      this.userNotifierL0.showWarningMessageRaw('Please open a workspace folder to register vaults.');
      return;
    }

    let vaults: VaultApiReply[];
    try {
      const client = await this.thorgClientProvider.getClient();
      vaults = await client.vaultClient.getVaultListForRegistration();
    } catch (error) {
      this.out.errorNoWaiting('Failed to fetch vaults for registration', new ValError(error));
      this.userNotifierL0.showErrorMessageRaw(
        'Failed to connect to server. Please ensure Thorg server is running.'
      );
      return;
    }

    if (vaults.length === 0) {
      this.userNotifierL0.showInfoMessageRaw('No unregistered vaults found in workspace.');
      return;
    }

    // Show vault picker
    const selectedVault = await this.showVaultPicker(vaults);
    if (selectedVault === null) {
      // User cancelled - no message needed (standard UX)
      return;
    }

    // Register the selected vault and wait for kernel to settle
    try {
      const client = await this.thorgClientProvider.getClient();
      const result = await client.vaultClient.registerVault({ path: selectedVault.path });

      await this.waiterForKernelToSettle.waitForSettle({
        message: `Registering vault "${result.vaultName}" - Indexing notes...`,
        timeoutMillis: SETTLE_TIMEOUT_MS,
      });

      await this.openRootMd(result.vaultPath);
      this.userNotifierL0.showInfoMessageRaw(`Vault '${result.vaultName}' registered successfully.`);
    } catch (error) {
      this.out.errorNoWaiting('Failed to register vault', new ValError(error));
      this.userNotifierL0.showErrorMessageRaw('Failed to register vault. Please try again.');
    }
  }

  private async showVaultPicker(vaults: VaultApiReply[]): Promise<VaultApiReply | null> {
    const picker: AsgardQuickPick<VaultApiReply> = this.asgardQuickPickFactory.create<VaultApiReply>({
      title: 'Select Vault to Register',
      placeholder: 'Choose a vault to register...',
    });

    // Format labels with truncation
    const choicesPromises = vaults.map(async (vault) => {
      const formattedLabel = await this.labelFormatter.formatVaultLabel(vault.name, vault.path);
      return {
        label: formattedLabel,
        data: vault,
      };
    });

    const choices: Array<AsgardQuickPickChoice<VaultApiReply>> = await Promise.all(choicesPromises);

    try {
      const result = await picker.show(choices);
      return result ? result.data : null;
    } finally {
      picker.dispose();
    }
  }

  private async handleCreateNewVault(): Promise<void> {
    const workspacePath = this.workspacePathProvider.getFirstWorkspaceFolderPath();
    if (!workspacePath) {
      this.userNotifierL0.showErrorMessageRaw('Please open a workspace folder before creating a vault.');
      return;
    }

    // Prompt for vault name
    const inputResult = await this.asgardQuickInputExecutor.execute({
      title: 'Create New Vault',
      prompt: 'Enter vault name',
      placeholder: 'my-vault',
      validator: this.fileNameValidator,
    });

    if (inputResult.cancelled || !inputResult.value) {
      this.userNotifierL0.showInfoMessageRaw('Vault creation cancelled.');
      return;
    }

    const vaultName = inputResult.value.trim();
    const vaultPath = path.join(workspacePath, vaultName);

    // Register the new vault and wait for kernel to settle
    try {
      const client = await this.thorgClientProvider.getClient();
      const result = await client.vaultClient.registerVault({ path: vaultPath });

      await this.waiterForKernelToSettle.waitForSettle({
        message: `Creating vault "${result.vaultName}" - Indexing notes...`,
        timeoutMillis: SETTLE_TIMEOUT_MS,
      });

      await this.openRootMd(result.vaultPath);
      this.userNotifierL0.showInfoMessageRaw(`Vault '${result.vaultName}' created successfully.`);
    } catch (error) {
      this.out.errorNoWaiting('Failed to create vault', new ValError(error));
      this.userNotifierL0.showErrorMessageRaw('Failed to create vault. Please try again.');
    }
  }

  private async openRootMd(vaultPath: string): Promise<void> {
    const rootMdPath = path.join(vaultPath, 'root.md');
    await this.fileOpener.openFilePath(rootMdPath);
  }
}
