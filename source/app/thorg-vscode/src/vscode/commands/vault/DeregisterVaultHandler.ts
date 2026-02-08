import {
  AsgardQuickPick,
  AsgardQuickPickChoice,
  AsgardQuickPickFactory,
  AsgardQuickConfirmationFactory,
  ConfirmationResult,
  Out,
  OutFactory,
  ThorgClientProvider,
  UserNotifierL0,
  VaultApiReply,
  WaiterForKernelToSettle,
} from '@thorg/core-shared';

const SETTLE_TIMEOUT_MS = 30_000;

/**
 * Handles vault de-registration flow.
 *
 * Orchestrates:
 * 1. Fetching vaults ordered by de-registration likelihood
 * 2. Presenting vault picker to user (auto-selects if single vault)
 * 3. Confirming the de-registration
 * 4. De-registering the vault via server
 * 5. Waiting for kernel to settle before showing completion
 */
export class DeregisterVaultHandler {
  private readonly out: Out;

  constructor(
    private readonly thorgClientProvider: ThorgClientProvider,
    private readonly asgardQuickPickFactory: AsgardQuickPickFactory,
    private readonly asgardQuickConfirmationFactory: AsgardQuickConfirmationFactory,
    private readonly userNotifierL0: UserNotifierL0,
    private readonly waiterForKernelToSettle: WaiterForKernelToSettle,
    outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('DeregisterVaultHandler');
  }

  async handleDeregisterVault(): Promise<void> {
    const client = await this.thorgClientProvider.getClient();

    // Step 1: Get vaults ordered by de-registration likelihood
    const vaults = await client.vaultClient.getVaultListForDeregistration();

    // Handle no vaults case
    if (vaults.length === 0) {
      this.userNotifierL0.showInfoMessageRaw(
        'No vaults are currently registered. Nothing to de-register.'
      );
      return;
    }

    // Step 2: If only one vault, use it directly (skip picker, still confirm)
    let selectedVault: VaultApiReply;
    if (vaults.length === 1) {
      selectedVault = vaults[0];
    } else {
      // Step 2b: Show vault picker for multiple vaults
      const vaultChoice = await this.showVaultPicker(vaults);
      if (vaultChoice === null) {
        // User cancelled selection - no message needed (standard UX)
        return;
      }
      selectedVault = vaultChoice;
    }

    // Step 3: Confirm de-registration
    const confirmationResult = await this.asgardQuickConfirmationFactory.confirm({
      title: 'Confirm Vault De-registration',
      question: `De-register vault "${selectedVault.name}"?`,
      confirmLabel: 'De-register',
      declineLabel: 'Cancel',
    });

    if (confirmationResult !== ConfirmationResult.CONFIRMED) {
      this.userNotifierL0.showInfoMessageRaw('Vault de-registration cancelled.');
      return;
    }

    // Step 4: De-register the vault and wait for kernel to settle
    await client.vaultClient.deregisterVault({ path: selectedVault.path });

    await this.waiterForKernelToSettle.waitForSettle({
      message: `De-registering vault "${selectedVault.name}"...`,
      timeoutMillis: SETTLE_TIMEOUT_MS,
    });

    this.userNotifierL0.showInfoMessageRaw(
      `Vault "${selectedVault.name}" has been de-registered from the workspace.`
    );
  }

  private async showVaultPicker(vaults: VaultApiReply[]): Promise<VaultApiReply | null> {
    const picker: AsgardQuickPick<VaultApiReply> = this.asgardQuickPickFactory.create<VaultApiReply>(
      {
        title: 'Select Vault to De-register',
        placeholder: 'Choose a vault to de-register from the workspace...',
      }
    );

    // Map vaults to picker choices - PRESERVING SERVER ORDER
    const pickerChoices: Array<AsgardQuickPickChoice<VaultApiReply>> = vaults.map((vault) => ({
      label: vault.name,
      description: vault.path,
      data: vault,
    }));

    try {
      const result = await picker.show(pickerChoices);
      return result ? result.data : null;
    } finally {
      picker.dispose();
    }
  }
}
