import { describe, it, expect, vi, beforeEach } from 'vitest';
import { RegisterVaultHandler } from './RegisterVaultHandler';
import {
  AsgardQuickPickFactory,
  AsgardQuickInputExecutor,
  FileOpener,
  NoOpOutFactory,
  ThorgClientProvider,
  UserNotifierL0,
  VaultApiReply,
  WorkspacePathProvider,
  AsgardQuickPick,
  AsgardQuickPickChoice,
  AsgardQuickInputResult,
  RegisterVaultApiReply,
  WaiterForKernelToSettle,
  WaitForKernelSettledResult,
} from '@thorg/core-shared';
import { QuickPickLabelFormatter, TestPaths } from '@thorg/core';

describe('RegisterVaultHandler', () => {
  let handler: RegisterVaultHandler;
  let mockThorgClientProvider: ThorgClientProvider;
  let mockAsgardQuickPickFactory: AsgardQuickPickFactory;
  let mockAsgardQuickInputExecutor: AsgardQuickInputExecutor;
  let mockUserNotifierL0: UserNotifierL0;
  let mockFileOpener: FileOpener;
  let mockWorkspacePathProvider: WorkspacePathProvider;
  let mockLabelFormatter: QuickPickLabelFormatter;
  let mockWaiterForKernelToSettle: WaiterForKernelToSettle;
  let mockVaultClient: {
    getVaultListForRegistration: ReturnType<typeof vi.fn>;
    registerVault: ReturnType<typeof vi.fn>;
  };
  let mockThorgClient: {
    vaultClient: typeof mockVaultClient;
  };
  let mockActionPicker: AsgardQuickPick<{ id: 'existing' | 'create' }>;
  let mockVaultPicker: AsgardQuickPick<VaultApiReply>;

  beforeEach(() => {
    // Create mock VaultClient
    mockVaultClient = {
      getVaultListForRegistration: vi.fn(),
      registerVault: vi.fn(),
    };

    // Create mock ThorgClient with nested vaultClient
    mockThorgClient = {
      vaultClient: mockVaultClient,
    };

    // Create mock ThorgClientProvider
    mockThorgClientProvider = {
      getClient: vi.fn().mockResolvedValue(mockThorgClient),
    } as unknown as ThorgClientProvider;

    // Create mock pickers
    mockActionPicker = {
      show: vi.fn(),
      dispose: vi.fn(),
    } as unknown as AsgardQuickPick<{ id: 'existing' | 'create' }>;

    mockVaultPicker = {
      show: vi.fn(),
      dispose: vi.fn(),
    } as unknown as AsgardQuickPick<VaultApiReply>;

    // Create mock AsgardQuickPickFactory that returns different pickers
    mockAsgardQuickPickFactory = {
      create: vi.fn().mockImplementation((config: { title: string }) => {
        if (config.title === 'Register Vault') {
          return mockActionPicker;
        }
        return mockVaultPicker;
      }),
    } as unknown as AsgardQuickPickFactory;

    // Create mock AsgardQuickInputExecutor
    mockAsgardQuickInputExecutor = {
      execute: vi.fn(),
    } as unknown as AsgardQuickInputExecutor;

    // Create mock UserNotifierL0
    mockUserNotifierL0 = {
      showInfoMessageRaw: vi.fn(),
      showWarningMessageRaw: vi.fn(),
      showErrorMessageRaw: vi.fn(),
    } as unknown as UserNotifierL0;

    // Create mock FileOpener
    mockFileOpener = {
      openFilePath: vi.fn().mockResolvedValue(undefined),
    } as unknown as FileOpener;

    // Create mock WorkspacePathProvider
    mockWorkspacePathProvider = {
      getFirstWorkspaceFolderPath: vi.fn(),
    } as unknown as WorkspacePathProvider;

    // Create mock QuickPickLabelFormatter
    mockLabelFormatter = {
      formatVaultLabel: vi.fn().mockImplementation((name: string, path: string) => `${name} - ${path}`),
    } as unknown as QuickPickLabelFormatter;

    // Create mock WaiterForKernelToSettle
    const settledResult: WaitForKernelSettledResult = { outcome: 'SETTLED' };
    mockWaiterForKernelToSettle = {
      waitForSettle: vi.fn().mockResolvedValue(settledResult),
    } as unknown as WaiterForKernelToSettle;

    handler = new RegisterVaultHandler(
      mockThorgClientProvider,
      mockAsgardQuickPickFactory,
      mockAsgardQuickInputExecutor,
      mockUserNotifierL0,
      mockFileOpener,
      mockWorkspacePathProvider,
      mockLabelFormatter,
      mockWaiterForKernelToSettle,
      new NoOpOutFactory()
    );
  });

  describe('handleRegisterVault', () => {
    describe('GIVEN user cancels action picker', () => {
      beforeEach(() => {
        vi.mocked(mockActionPicker.show).mockResolvedValue(null);
      });

      it('THEN should not show any message', async () => {
        await handler.handleRegisterVault();

        expect(mockUserNotifierL0.showInfoMessageRaw).not.toHaveBeenCalled();
        expect(mockUserNotifierL0.showWarningMessageRaw).not.toHaveBeenCalled();
        expect(mockUserNotifierL0.showErrorMessageRaw).not.toHaveBeenCalled();
      });

      it('THEN should dispose action picker', async () => {
        await handler.handleRegisterVault();

        expect(mockActionPicker.dispose).toHaveBeenCalled();
      });

      it('THEN should not call server', async () => {
        await handler.handleRegisterVault();

        expect(mockThorgClientProvider.getClient).not.toHaveBeenCalled();
      });
    });

    describe('GIVEN user selects "Add existing unregistered vault"', () => {
      beforeEach(() => {
        vi.mocked(mockActionPicker.show).mockResolvedValue({
          label: 'Add existing unregistered vault',
          data: { id: 'existing', label: '', description: '' },
        } as AsgardQuickPickChoice<{ id: 'existing' | 'create' }>);
      });

      describe('AND no workspace folder is open', () => {
        beforeEach(() => {
          vi.mocked(mockWorkspacePathProvider.getFirstWorkspaceFolderPath).mockReturnValue(null);
        });

        it('THEN shows warning message about opening workspace', async () => {
          await handler.handleRegisterVault();

          expect(mockUserNotifierL0.showWarningMessageRaw).toHaveBeenCalledWith(
            'Please open a workspace folder to register vaults.'
          );
        });

        it('THEN should not call server', async () => {
          await handler.handleRegisterVault();

          expect(mockVaultClient.getVaultListForRegistration).not.toHaveBeenCalled();
        });
      });

      describe('AND workspace is open', () => {
        const workspacePath = TestPaths.join(TestPaths.workspace(), 'path');

        beforeEach(() => {
          vi.mocked(mockWorkspacePathProvider.getFirstWorkspaceFolderPath).mockReturnValue(
            workspacePath
          );
        });

        describe('AND server call fails', () => {
          beforeEach(() => {
            vi.mocked(mockVaultClient.getVaultListForRegistration).mockRejectedValue(
              new Error('Server unavailable')
            );
          });

          it('THEN shows user-friendly error message', async () => {
            await handler.handleRegisterVault();

            expect(mockUserNotifierL0.showErrorMessageRaw).toHaveBeenCalledWith(
              'Failed to connect to server. Please ensure Thorg server is running.'
            );
          });
        });

        describe('AND no vaults available', () => {
          beforeEach(() => {
            vi.mocked(mockVaultClient.getVaultListForRegistration).mockResolvedValue([]);
          });

          it('THEN shows info message about no available vaults', async () => {
            await handler.handleRegisterVault();

            expect(mockUserNotifierL0.showInfoMessageRaw).toHaveBeenCalledWith(
              'No unregistered vaults found in workspace.'
            );
          });

          it('THEN should not show vault picker', async () => {
            await handler.handleRegisterVault();

            expect(mockVaultPicker.show).not.toHaveBeenCalled();
          });
        });

        describe('AND vaults are available', () => {
          const vault1Path = TestPaths.vaultPath('vault1');
          const vault2Path = TestPaths.vaultPath('vault2');
          const vaults: VaultApiReply[] = [
            { name: 'vault-1', path: vault1Path },
            { name: 'vault-2', path: vault2Path },
          ];

          beforeEach(() => {
            vi.mocked(mockVaultClient.getVaultListForRegistration).mockResolvedValue(vaults);
          });

          it('THEN shows vault picker with formatted labels', async () => {
            vi.mocked(mockVaultPicker.show).mockResolvedValue(null);

            await handler.handleRegisterVault();

            expect(mockAsgardQuickPickFactory.create).toHaveBeenCalledWith({
              title: 'Select Vault to Register',
              placeholder: 'Choose a vault to register...',
            });
            expect(mockVaultPicker.show).toHaveBeenCalled();
          });

          it('THEN formats vault labels using label formatter', async () => {
            vi.mocked(mockVaultPicker.show).mockResolvedValue(null);

            await handler.handleRegisterVault();

            expect(mockLabelFormatter.formatVaultLabel).toHaveBeenCalledWith(
              'vault-1',
              vault1Path
            );
            expect(mockLabelFormatter.formatVaultLabel).toHaveBeenCalledWith(
              'vault-2',
              vault2Path
            );
          });

          describe('AND user cancels vault picker', () => {
            beforeEach(() => {
              vi.mocked(mockVaultPicker.show).mockResolvedValue(null);
            });

            it('THEN should not call registerVault', async () => {
              await handler.handleRegisterVault();

              expect(mockVaultClient.registerVault).not.toHaveBeenCalled();
            });

            it('THEN should not show any message', async () => {
              await handler.handleRegisterVault();

              // Only the action picker messages should not be shown due to cancel
              expect(mockUserNotifierL0.showInfoMessageRaw).not.toHaveBeenCalled();
            });

            it('THEN should dispose vault picker', async () => {
              await handler.handleRegisterVault();

              expect(mockVaultPicker.dispose).toHaveBeenCalled();
            });
          });

          describe('AND user selects vault', () => {
            const selectedVault = vaults[0];

            beforeEach(() => {
              vi.mocked(mockVaultPicker.show).mockResolvedValue({
                label: `vault-1 - ${vault1Path}`,
                data: selectedVault,
              } as AsgardQuickPickChoice<VaultApiReply>);
            });

            describe('AND register call fails', () => {
              beforeEach(() => {
                vi.mocked(mockVaultClient.registerVault).mockRejectedValue(
                  new Error('Registration failed')
                );
              });

              it('THEN shows user-friendly error message', async () => {
                await handler.handleRegisterVault();

                expect(mockUserNotifierL0.showErrorMessageRaw).toHaveBeenCalledWith(
                  'Failed to register vault. Please try again.'
                );
              });
            });

            describe('AND register call succeeds', () => {
              const registerResult: RegisterVaultApiReply = {
                vaultPath: vault1Path,
                vaultName: 'vault-1',
                rootMdCreated: false,
              };

              beforeEach(() => {
                vi.mocked(mockVaultClient.registerVault).mockResolvedValue(registerResult);
              });

              it('THEN calls registerVault with correct path', async () => {
                await handler.handleRegisterVault();

                expect(mockVaultClient.registerVault).toHaveBeenCalledWith({
                  path: selectedVault.path,
                });
              });

              it('THEN waits for kernel to settle after registration', async () => {
                await handler.handleRegisterVault();

                expect(mockWaiterForKernelToSettle.waitForSettle).toHaveBeenCalledWith({
                  message: 'Registering vault "vault-1" - Indexing notes...',
                  timeoutMillis: 30_000,
                });
              });

              it('THEN opens root.md', async () => {
                await handler.handleRegisterVault();

                expect(mockFileOpener.openFilePath).toHaveBeenCalledWith(
                  TestPaths.join(vault1Path, 'root.md')
                );
              });

              it('THEN shows success message', async () => {
                await handler.handleRegisterVault();

                expect(mockUserNotifierL0.showInfoMessageRaw).toHaveBeenCalledWith(
                  "Vault 'vault-1' registered successfully."
                );
              });
            });
          });
        });
      });
    });

    describe('GIVEN user selects "Create new vault"', () => {
      beforeEach(() => {
        vi.mocked(mockActionPicker.show).mockResolvedValue({
          label: 'Create new vault',
          data: { id: 'create', label: '', description: '' },
        } as AsgardQuickPickChoice<{ id: 'existing' | 'create' }>);
      });

      describe('AND no workspace folder open', () => {
        beforeEach(() => {
          vi.mocked(mockWorkspacePathProvider.getFirstWorkspaceFolderPath).mockReturnValue(null);
        });

        it('THEN shows error message', async () => {
          await handler.handleRegisterVault();

          expect(mockUserNotifierL0.showErrorMessageRaw).toHaveBeenCalledWith(
            'Please open a workspace folder before creating a vault.'
          );
        });

        it('THEN should not prompt for vault name', async () => {
          await handler.handleRegisterVault();

          expect(mockAsgardQuickInputExecutor.execute).not.toHaveBeenCalled();
        });
      });

      describe('AND workspace folder is open', () => {
        const workspacePathForCreate = TestPaths.join(TestPaths.workspace(), 'path');

        beforeEach(() => {
          vi.mocked(mockWorkspacePathProvider.getFirstWorkspaceFolderPath).mockReturnValue(
            workspacePathForCreate
          );
        });

        it('THEN prompts for vault name with validation', async () => {
          vi.mocked(mockAsgardQuickInputExecutor.execute).mockResolvedValue({ cancelled: true });

          await handler.handleRegisterVault();

          expect(mockAsgardQuickInputExecutor.execute).toHaveBeenCalledWith(
            expect.objectContaining({
              title: 'Create New Vault',
              prompt: 'Enter vault name',
              placeholder: 'my-vault',
              validator: expect.any(Object),
            })
          );
        });

        describe('AND user cancels input', () => {
          beforeEach(() => {
            vi.mocked(mockAsgardQuickInputExecutor.execute).mockResolvedValue({
              cancelled: true,
            } as AsgardQuickInputResult);
          });

          it('THEN shows cancellation message', async () => {
            await handler.handleRegisterVault();

            expect(mockUserNotifierL0.showInfoMessageRaw).toHaveBeenCalledWith(
              'Vault creation cancelled.'
            );
          });

          it('THEN should not call registerVault', async () => {
            await handler.handleRegisterVault();

            expect(mockVaultClient.registerVault).not.toHaveBeenCalled();
          });
        });

        describe('AND user enters valid name', () => {
          beforeEach(() => {
            vi.mocked(mockAsgardQuickInputExecutor.execute).mockResolvedValue({
              cancelled: false,
              value: 'my-new-vault',
            } as AsgardQuickInputResult);
          });

          describe('AND register call fails', () => {
            beforeEach(() => {
              vi.mocked(mockVaultClient.registerVault).mockRejectedValue(
                new Error('Creation failed')
              );
            });

            it('THEN shows user-friendly error message', async () => {
              await handler.handleRegisterVault();

              expect(mockUserNotifierL0.showErrorMessageRaw).toHaveBeenCalledWith(
                'Failed to create vault. Please try again.'
              );
            });
          });

          describe('AND register call succeeds', () => {
            const newVaultPath = TestPaths.join(workspacePathForCreate, 'my-new-vault');
            const registerResult: RegisterVaultApiReply = {
              vaultPath: newVaultPath,
              vaultName: 'my-new-vault',
              rootMdCreated: true,
            };

            beforeEach(() => {
              vi.mocked(mockVaultClient.registerVault).mockResolvedValue(registerResult);
            });

            it('THEN calls registerVault with correct path', async () => {
              await handler.handleRegisterVault();

              expect(mockVaultClient.registerVault).toHaveBeenCalledWith({
                path: newVaultPath,
              });
            });

            it('THEN waits for kernel to settle after creation', async () => {
              await handler.handleRegisterVault();

              expect(mockWaiterForKernelToSettle.waitForSettle).toHaveBeenCalledWith({
                message: 'Creating vault "my-new-vault" - Indexing notes...',
                timeoutMillis: 30_000,
              });
            });

            it('THEN opens root.md', async () => {
              await handler.handleRegisterVault();

              expect(mockFileOpener.openFilePath).toHaveBeenCalledWith(
                TestPaths.join(newVaultPath, 'root.md')
              );
            });

            it('THEN shows success message', async () => {
              await handler.handleRegisterVault();

              expect(mockUserNotifierL0.showInfoMessageRaw).toHaveBeenCalledWith(
                "Vault 'my-new-vault' created successfully."
              );
            });
          });
        });
      });
    });
  });
});
