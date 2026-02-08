import { describe, it, expect, vi, beforeEach } from 'vitest';
import { DeregisterVaultHandler } from './DeregisterVaultHandler';
import {
  AsgardQuickPickFactory,
  AsgardQuickConfirmationFactory,
  AsgardQuickConfirmationConfig,
  ConfirmationResult,
  NoOpOutFactory,
  ThorgClientProvider,
  UserNotifierL0,
  VaultApiReply,
  AsgardQuickPick,
  AsgardQuickPickChoice,
  WaiterForKernelToSettle,
  WaitForKernelSettledResult,
} from '@thorg/core-shared';
import { TestPaths } from '@thorg/core';

describe('DeregisterVaultHandler', () => {
  let handler: DeregisterVaultHandler;
  let mockThorgClientProvider: ThorgClientProvider;
  let mockAsgardQuickPickFactory: AsgardQuickPickFactory;
  let mockAsgardQuickConfirmationFactory: AsgardQuickConfirmationFactory;
  let mockUserNotifierL0: UserNotifierL0;
  let mockWaiterForKernelToSettle: WaiterForKernelToSettle;
  let mockVaultClient: {
    getVaultListForDeregistration: ReturnType<typeof vi.fn>;
    deregisterVault: ReturnType<typeof vi.fn>;
  };
  let mockThorgClient: {
    vaultClient: typeof mockVaultClient;
  };
  let mockPicker: AsgardQuickPick<VaultApiReply>;

  beforeEach(() => {
    // Create mock VaultClient
    mockVaultClient = {
      getVaultListForDeregistration: vi.fn(),
      deregisterVault: vi.fn(),
    };

    // Create mock ThorgClient with nested vaultClient
    mockThorgClient = {
      vaultClient: mockVaultClient,
    };

    // Create mock ThorgClientProvider
    mockThorgClientProvider = {
      getClient: vi.fn().mockResolvedValue(mockThorgClient),
    } as unknown as ThorgClientProvider;

    // Create mock AsgardQuickPick
    mockPicker = {
      show: vi.fn(),
      dispose: vi.fn(),
    } as unknown as AsgardQuickPick<VaultApiReply>;

    // Create mock AsgardQuickPickFactory
    mockAsgardQuickPickFactory = {
      create: vi.fn().mockReturnValue(mockPicker),
    } as unknown as AsgardQuickPickFactory;

    // Create mock AsgardQuickConfirmationFactory
    mockAsgardQuickConfirmationFactory = {
      confirm: vi.fn(),
    } as unknown as AsgardQuickConfirmationFactory;

    // Create mock UserNotifierL0
    mockUserNotifierL0 = {
      showInfoMessageRaw: vi.fn(),
    } as unknown as UserNotifierL0;

    // Create mock WaiterForKernelToSettle
    const settledResult: WaitForKernelSettledResult = { outcome: 'SETTLED' };
    mockWaiterForKernelToSettle = {
      waitForSettle: vi.fn().mockResolvedValue(settledResult),
    } as unknown as WaiterForKernelToSettle;

    handler = new DeregisterVaultHandler(
      mockThorgClientProvider,
      mockAsgardQuickPickFactory,
      mockAsgardQuickConfirmationFactory,
      mockUserNotifierL0,
      mockWaiterForKernelToSettle,
      new NoOpOutFactory()
    );
  });

  describe('handleDeregisterVault', () => {
    describe('GIVEN no vaults registered', () => {
      beforeEach(() => {
        vi.mocked(mockVaultClient.getVaultListForDeregistration).mockResolvedValue([]);
      });

      it('THEN should show info message about no vaults', async () => {
        // WHEN
        await handler.handleDeregisterVault();

        // THEN
        expect(mockUserNotifierL0.showInfoMessageRaw).toHaveBeenCalledWith(
          'No vaults are currently registered. Nothing to de-register.'
        );
      });

      it('THEN should not show vault picker', async () => {
        // WHEN
        await handler.handleDeregisterVault();

        // THEN
        expect(mockAsgardQuickPickFactory.create).not.toHaveBeenCalled();
      });

      it('THEN should not show confirmation dialog', async () => {
        // WHEN
        await handler.handleDeregisterVault();

        // THEN
        expect(mockAsgardQuickConfirmationFactory.confirm).not.toHaveBeenCalled();
      });
    });

    describe('GIVEN single vault registered', () => {
      const singleVault: VaultApiReply = {
        name: 'my-vault',
        path: TestPaths.vaultPath('vault'),
      };

      beforeEach(() => {
        vi.mocked(mockVaultClient.getVaultListForDeregistration).mockResolvedValue([singleVault]);
      });

      it('THEN should auto-select the vault without showing picker', async () => {
        // GIVEN
        vi.mocked(mockAsgardQuickConfirmationFactory.confirm).mockResolvedValue(
          ConfirmationResult.CONFIRMED
        );

        // WHEN
        await handler.handleDeregisterVault();

        // THEN
        expect(mockAsgardQuickPickFactory.create).not.toHaveBeenCalled();
        expect(mockAsgardQuickConfirmationFactory.confirm).toHaveBeenCalledWith({
          title: 'Confirm Vault De-registration',
          question: `De-register vault "${singleVault.name}"?`,
          confirmLabel: 'De-register',
          declineLabel: 'Cancel',
        });
      });

      it('THEN should de-register vault when confirmed', async () => {
        // GIVEN
        vi.mocked(mockAsgardQuickConfirmationFactory.confirm).mockResolvedValue(
          ConfirmationResult.CONFIRMED
        );

        // WHEN
        await handler.handleDeregisterVault();

        // THEN
        expect(mockVaultClient.deregisterVault).toHaveBeenCalledWith({
          path: singleVault.path,
        });
        expect(mockUserNotifierL0.showInfoMessageRaw).toHaveBeenCalledWith(
          `Vault "${singleVault.name}" has been de-registered from the workspace.`
        );
      });

      it('THEN should show cancellation message when confirmation declined', async () => {
        // GIVEN
        vi.mocked(mockAsgardQuickConfirmationFactory.confirm).mockResolvedValue(
          ConfirmationResult.NOT_CONFIRMED
        );

        // WHEN
        await handler.handleDeregisterVault();

        // THEN
        expect(mockVaultClient.deregisterVault).not.toHaveBeenCalled();
        expect(mockUserNotifierL0.showInfoMessageRaw).toHaveBeenCalledWith(
          'Vault de-registration cancelled.'
        );
      });
    });

    describe('GIVEN multiple vaults registered', () => {
      const vaults: VaultApiReply[] = [
        { name: 'vault-1', path: TestPaths.vaultPath('vault1') },
        { name: 'vault-2', path: TestPaths.vaultPath('vault2') },
      ];

      beforeEach(() => {
        vi.mocked(mockVaultClient.getVaultListForDeregistration).mockResolvedValue(vaults);
      });

      it('THEN should show vault picker', async () => {
        // GIVEN
        vi.mocked(mockPicker.show).mockResolvedValue(null);

        // WHEN
        await handler.handleDeregisterVault();

        // THEN
        expect(mockAsgardQuickPickFactory.create).toHaveBeenCalledWith({
          title: 'Select Vault to De-register',
          placeholder: 'Choose a vault to de-register from the workspace...',
        });
        expect(mockPicker.show).toHaveBeenCalled();
      });

      describe('WHEN user cancels vault selection', () => {
        beforeEach(() => {
          vi.mocked(mockPicker.show).mockResolvedValue(null);
        });

        it('THEN should not show confirmation dialog', async () => {
          // WHEN
          await handler.handleDeregisterVault();

          // THEN
          expect(mockAsgardQuickConfirmationFactory.confirm).not.toHaveBeenCalled();
        });

        it('THEN should not call deregisterVault', async () => {
          // WHEN
          await handler.handleDeregisterVault();

          // THEN
          expect(mockVaultClient.deregisterVault).not.toHaveBeenCalled();
        });

        it('THEN should not show any message', async () => {
          // WHEN
          await handler.handleDeregisterVault();

          // THEN
          expect(mockUserNotifierL0.showInfoMessageRaw).not.toHaveBeenCalled();
        });

        it('THEN should dispose picker', async () => {
          // WHEN
          await handler.handleDeregisterVault();

          // THEN
          expect(mockPicker.dispose).toHaveBeenCalled();
        });
      });

      describe('WHEN user selects vault but declines confirmation', () => {
        const selectedVault = vaults[1];

        beforeEach(() => {
          vi.mocked(mockPicker.show).mockResolvedValue({
            label: selectedVault.name,
            description: selectedVault.path,
            data: selectedVault,
          } as AsgardQuickPickChoice<VaultApiReply>);

          vi.mocked(mockAsgardQuickConfirmationFactory.confirm).mockResolvedValue(
            ConfirmationResult.NOT_CONFIRMED
          );
        });

        it('THEN should show cancellation message', async () => {
          // WHEN
          await handler.handleDeregisterVault();

          // THEN
          expect(mockUserNotifierL0.showInfoMessageRaw).toHaveBeenCalledWith(
            'Vault de-registration cancelled.'
          );
        });

        it('THEN should not call deregisterVault', async () => {
          // WHEN
          await handler.handleDeregisterVault();

          // THEN
          expect(mockVaultClient.deregisterVault).not.toHaveBeenCalled();
        });
      });

      describe('WHEN user selects vault and confirms', () => {
        const selectedVault = vaults[1];

        beforeEach(() => {
          vi.mocked(mockPicker.show).mockResolvedValue({
            label: selectedVault.name,
            description: selectedVault.path,
            data: selectedVault,
          } as AsgardQuickPickChoice<VaultApiReply>);

          vi.mocked(mockAsgardQuickConfirmationFactory.confirm).mockResolvedValue(
            ConfirmationResult.CONFIRMED
          );
        });

        it('THEN should call deregisterVault with correct path', async () => {
          // WHEN
          await handler.handleDeregisterVault();

          // THEN
          expect(mockVaultClient.deregisterVault).toHaveBeenCalledWith({
            path: selectedVault.path,
          });
        });

        it('THEN should wait for kernel to settle after deregistration', async () => {
          // WHEN
          await handler.handleDeregisterVault();

          // THEN
          expect(mockWaiterForKernelToSettle.waitForSettle).toHaveBeenCalledWith({
            message: `De-registering vault "${selectedVault.name}"...`,
            timeoutMillis: 30_000,
          });
        });

        it('THEN should show success message with vault name', async () => {
          // WHEN
          await handler.handleDeregisterVault();

          // THEN
          expect(mockUserNotifierL0.showInfoMessageRaw).toHaveBeenCalledWith(
            `Vault "${selectedVault.name}" has been de-registered from the workspace.`
          );
        });

        it('THEN should dispose picker', async () => {
          // WHEN
          await handler.handleDeregisterVault();

          // THEN
          expect(mockPicker.dispose).toHaveBeenCalled();
        });
      });
    });

    describe('picker behavior', () => {
      const vaultAPath = TestPaths.vaultPath('a');
      const vaultBPath = TestPaths.vaultPath('b');
      const vaultCPath = TestPaths.vaultPath('c');
      const vaults: VaultApiReply[] = [
        { name: 'vault-a', path: vaultAPath },
        { name: 'vault-b', path: vaultBPath },
        { name: 'vault-c', path: vaultCPath },
      ];

      beforeEach(() => {
        vi.mocked(mockVaultClient.getVaultListForDeregistration).mockResolvedValue(vaults);
        vi.mocked(mockPicker.show).mockResolvedValue(null);
      });

      it('THEN should preserve server order in choices', async () => {
        // WHEN
        await handler.handleDeregisterVault();

        // THEN
        const showCall = vi.mocked(mockPicker.show).mock.calls[0];
        const choices = showCall[0] as Array<AsgardQuickPickChoice<VaultApiReply>>;

        expect(choices).toHaveLength(3);
        expect(choices[0].data).toBe(vaults[0]);
        expect(choices[1].data).toBe(vaults[1]);
        expect(choices[2].data).toBe(vaults[2]);
      });

      it('THEN should display vault name as label', async () => {
        // WHEN
        await handler.handleDeregisterVault();

        // THEN
        const showCall = vi.mocked(mockPicker.show).mock.calls[0];
        const choices = showCall[0] as Array<AsgardQuickPickChoice<VaultApiReply>>;

        expect(choices[0].label).toBe('vault-a');
        expect(choices[1].label).toBe('vault-b');
        expect(choices[2].label).toBe('vault-c');
      });

      it('THEN should display vault path as description', async () => {
        // WHEN
        await handler.handleDeregisterVault();

        // THEN
        const showCall = vi.mocked(mockPicker.show).mock.calls[0];
        const choices = showCall[0] as Array<AsgardQuickPickChoice<VaultApiReply>>;

        expect(choices[0].description).toBe(vaultAPath);
        expect(choices[1].description).toBe(vaultBPath);
        expect(choices[2].description).toBe(vaultCPath);
      });
    });
  });
});
