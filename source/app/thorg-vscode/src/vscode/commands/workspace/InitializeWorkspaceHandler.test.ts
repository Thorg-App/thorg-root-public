import { describe, it, expect, beforeEach, vi, Mock } from 'vitest';
import * as vscode from 'vscode';
import { InitializeWorkspaceHandler } from './InitializeWorkspaceHandler';
import {
  AsgardQuickConfirmationFactory,
  AsgardQuickInputExecutor,
  ConfirmationResult,
  NoOpOutFactory,
  WorkspacePathProvider,
  AsgardQuickInputResult,
} from '@thorg/core-shared';
import {
  WorkspaceInitializer,
  RootMdAlreadyExistsError,
  TestPaths,
} from '@thorg/core';
import { PendingWalkthroughFlagManager } from '../../startup/walkthrough';

// Mock vscode module
vi.mock('vscode', () => ({
  window: {
    showWarningMessage: vi.fn(),
    showInformationMessage: vi.fn(),
    showErrorMessage: vi.fn(),
  },
  commands: {
    executeCommand: vi.fn().mockResolvedValue(undefined),
  },
}));

describe('InitializeWorkspaceHandler', () => {
  let handler: InitializeWorkspaceHandler;
  let mockWorkspacePathProvider: WorkspacePathProvider;
  let mockConfirmationFactory: AsgardQuickConfirmationFactory;
  let mockQuickInputExecutor: AsgardQuickInputExecutor;
  let mockWorkspaceInitializer: WorkspaceInitializer;
  let mockPendingWalkthroughFlagManager: PendingWalkthroughFlagManager;

  beforeEach(() => {
    vi.clearAllMocks();

    // Mock WorkspacePathProvider
    mockWorkspacePathProvider = {
      getFirstWorkspaceFolderPath: vi.fn(),
    } as unknown as WorkspacePathProvider;

    // Mock AsgardQuickConfirmationFactory
    mockConfirmationFactory = {
      confirm: vi.fn(),
    } as unknown as AsgardQuickConfirmationFactory;

    // Mock AsgardQuickInputExecutor
    mockQuickInputExecutor = {
      execute: vi.fn(),
    } as unknown as AsgardQuickInputExecutor;

    // Mock WorkspaceInitializer
    mockWorkspaceInitializer = {
      initialize: vi.fn().mockResolvedValue({ success: true, vaultPath: TestPaths.join(TestPaths.workspace(), 'notes') }),
    } as unknown as WorkspaceInitializer;

    // Mock PendingWalkthroughFlagManager
    mockPendingWalkthroughFlagManager = {
      setFlag: vi.fn().mockResolvedValue(undefined),
      consumeFlag: vi.fn().mockResolvedValue(false),
    } as unknown as PendingWalkthroughFlagManager;

    handler = new InitializeWorkspaceHandler(
      mockWorkspacePathProvider,
      mockConfirmationFactory,
      mockQuickInputExecutor,
      mockWorkspaceInitializer,
      mockPendingWalkthroughFlagManager,
      new NoOpOutFactory()
    );
  });

  /**
   * Sets up the standard "new workspace" flow where confirmation and input succeed.
   */
  function setupSuccessfulInitFlow(): void {
    vi.mocked(mockWorkspacePathProvider.getFirstWorkspaceFolderPath).mockReturnValue(TestPaths.workspace());
    vi.mocked(mockConfirmationFactory.confirm).mockResolvedValue(ConfirmationResult.CONFIRMED);
    vi.mocked(mockQuickInputExecutor.execute).mockResolvedValue({
      cancelled: false,
      value: 'notes',
    } as AsgardQuickInputResult);
  }

  describe('GIVEN no workspace folder open', () => {
    beforeEach(() => {
      vi.mocked(mockWorkspacePathProvider.getFirstWorkspaceFolderPath).mockReturnValue(null);
    });

    it('THEN shows warning message', async () => {
      await handler.handleInitialize();

      expect(vscode.window.showWarningMessage).toHaveBeenCalledWith(
        'No workspace folder is open. Please open a folder first.'
      );
    });

    it('THEN does not show confirmation dialog', async () => {
      await handler.handleInitialize();

      expect(mockConfirmationFactory.confirm).not.toHaveBeenCalled();
    });
  });

  // Note: Testing "already initialized" scenario requires mocking Directory/AsgardFile
  // which is complex due to the classes being instantiated inside the handler.
  // Full integration testing would verify the "workspace already initialized" path.

  describe('GIVEN workspace folder open AND not initialized', () => {
    const workspacePath = TestPaths.workspace();

    beforeEach(() => {
      vi.mocked(mockWorkspacePathProvider.getFirstWorkspaceFolderPath).mockReturnValue(workspacePath);
    });

    describe('WHEN user cancels confirmation dialog', () => {
      beforeEach(() => {
        vi.mocked(mockConfirmationFactory.confirm).mockResolvedValue(ConfirmationResult.NOT_CONFIRMED);
      });

      it('THEN shows confirmation dialog with correct parameters', async () => {
        await handler.handleInitialize();

        expect(mockConfirmationFactory.confirm).toHaveBeenCalledWith({
          title: `Initialize [${workspacePath}] as Thorg Workspace?`,
          question: 'This will create a .thorg/ directory with workspace metadata.',
          confirmLabel: 'Initialize',
          declineLabel: 'Cancel',
        });
      });

      it('THEN does not prompt for vault name', async () => {
        await handler.handleInitialize();

        expect(mockQuickInputExecutor.execute).not.toHaveBeenCalled();
      });

      it('THEN returns without error', async () => {
        await expect(handler.handleInitialize()).resolves.toBeUndefined();
      });
    });

    describe('WHEN user confirms initialization', () => {
      beforeEach(() => {
        vi.mocked(mockConfirmationFactory.confirm).mockResolvedValue(ConfirmationResult.CONFIRMED);
      });

      it('THEN prompts for vault name', async () => {
        vi.mocked(mockQuickInputExecutor.execute).mockResolvedValue({ cancelled: true });

        await handler.handleInitialize();

        expect(mockQuickInputExecutor.execute).toHaveBeenCalledWith(
          expect.objectContaining({
            title: 'Name your vault',
            prompt: 'A vault is a directory where your notes are stored.',
            placeholder: 'notes',
            validator: expect.any(Object),
          })
        );
      });

      describe('AND user cancels vault name input', () => {
        beforeEach(() => {
          vi.mocked(mockQuickInputExecutor.execute).mockResolvedValue({
            cancelled: true,
          } as AsgardQuickInputResult);
        });

        it('THEN does not initialize workspace', async () => {
          await handler.handleInitialize();

          expect(mockWorkspaceInitializer.initialize).not.toHaveBeenCalled();
        });

        it('THEN returns without error', async () => {
          await expect(handler.handleInitialize()).resolves.toBeUndefined();
        });

        it('THEN does NOT set pending walkthrough flag', async () => {
          await handler.handleInitialize();

          expect(mockPendingWalkthroughFlagManager.setFlag).not.toHaveBeenCalled();
        });
      });

      describe('AND user enters valid vault name', () => {
        beforeEach(() => {
          vi.mocked(mockQuickInputExecutor.execute).mockResolvedValue({
            cancelled: false,
            value: 'my-vault',
          } as AsgardQuickInputResult);
        });

        it('THEN initializes workspace with correct parameters', async () => {
          await handler.handleInitialize();

          expect(mockWorkspaceInitializer.initialize).toHaveBeenCalledWith({
            startDirectory: expect.objectContaining({ path: expect.objectContaining({ path: workspacePath }) }),
            vaultRelativePath: 'my-vault',
          });
        });

        describe('AND initialization succeeds', () => {
          const myVaultPath = TestPaths.join(workspacePath, 'my-vault');

          beforeEach(() => {
            vi.mocked(mockWorkspaceInitializer.initialize).mockResolvedValue({
              success: true,
              vaultPath: myVaultPath,
            });
          });

          it('THEN shows modal success message', async () => {
            await handler.handleInitialize();

            expect(vscode.window.showInformationMessage).toHaveBeenCalledWith(
              'Workspace initialized successfully! You must reload to complete setup.',
              { modal: true },
              'Reload Now'
            );
          });

          describe('AND user clicks "Reload Now"', () => {
            beforeEach(() => {
              vi.mocked(vscode.window.showInformationMessage).mockResolvedValue('Reload Now' as unknown as vscode.MessageItem);
            });

            it('THEN reloads the window', async () => {
              await handler.handleInitialize();

              expect(vscode.commands.executeCommand).toHaveBeenCalledWith(
                'workbench.action.reloadWindow'
              );
            });
          });

          describe('AND user dismisses modal without clicking', () => {
            beforeEach(() => {
              vi.mocked(vscode.window.showInformationMessage).mockResolvedValue(undefined);
            });

            it('THEN does NOT reload the window', async () => {
              await handler.handleInitialize();

              expect(vscode.commands.executeCommand).not.toHaveBeenCalledWith(
                'workbench.action.reloadWindow'
              );
            });
          });

          it('THEN sets pending walkthrough flag', async () => {
            await handler.handleInitialize();

            expect(mockPendingWalkthroughFlagManager.setFlag).toHaveBeenCalled();
          });
        });

        describe('AND RootMdAlreadyExistsError is thrown', () => {
          beforeEach(() => {
            vi.mocked(mockWorkspaceInitializer.initialize).mockRejectedValue(
              new RootMdAlreadyExistsError(TestPaths.join(workspacePath, 'my-vault'))
            );
          });

          it('THEN shows error message with retry button', async () => {
            vi.mocked(vscode.window.showErrorMessage).mockResolvedValue(undefined);

            await handler.handleInitialize();

            expect(vscode.window.showErrorMessage).toHaveBeenCalledWith(
              'Cannot initialize: root.md already exists at [my-vault/root.md].',
              'Retry Init Workspace'
            );
          });

          it('THEN does NOT set pending walkthrough flag', async () => {
            vi.mocked(vscode.window.showErrorMessage).mockResolvedValue(undefined);

            await handler.handleInitialize();

            expect(mockPendingWalkthroughFlagManager.setFlag).not.toHaveBeenCalled();
          });

          describe('AND user clicks "Retry Init Workspace"', () => {
            beforeEach(() => {
              (vi.mocked(vscode.window.showErrorMessage) as unknown as Mock).mockResolvedValue('Retry Init Workspace');
            });

            it('THEN re-executes the initialize command', async () => {
              await handler.handleInitialize();

              expect(vscode.commands.executeCommand).toHaveBeenCalledWith(
                'thorg.workspace.initialize'
              );
            });
          });

          describe('AND user dismisses error without clicking', () => {
            beforeEach(() => {
              vi.mocked(vscode.window.showErrorMessage).mockResolvedValue(undefined);
            });

            it('THEN does NOT re-execute the initialize command', async () => {
              await handler.handleInitialize();

              expect(vscode.commands.executeCommand).not.toHaveBeenCalledWith(
                'thorg.workspace.initialize'
              );
            });
          });
        });

        describe('AND unexpected error is thrown', () => {
          const unexpectedError = new Error('Unexpected file system error');

          beforeEach(() => {
            vi.mocked(mockWorkspaceInitializer.initialize).mockRejectedValue(unexpectedError);
          });

          it('THEN rethrows the error', async () => {
            await expect(handler.handleInitialize()).rejects.toThrow('Unexpected file system error');
          });
        });
      });

      describe('AND vault name has whitespace', () => {
        beforeEach(() => {
          vi.mocked(mockQuickInputExecutor.execute).mockResolvedValue({
            cancelled: false,
            value: '  my-vault  ',
          } as AsgardQuickInputResult);
        });

        it('THEN trims the vault name before initialization', async () => {
          await handler.handleInitialize();

          expect(mockWorkspaceInitializer.initialize).toHaveBeenCalledWith(
            expect.objectContaining({
              vaultRelativePath: 'my-vault',
            })
          );
        });
      });
    });
  });

  describe('Smart default vault name', () => {
    // Note: Testing the smart default requires mocking Directory.resolveDirectory().exists()
    // which happens internally. For unit tests, we verify the default is passed to execute.
    // Integration tests would verify the full increment logic.

    describe('GIVEN workspace with no "notes" directory', () => {
      beforeEach(() => {
        setupSuccessfulInitFlow();
      });

      it('THEN defaults to "notes"', async () => {
        await handler.handleInitialize();

        expect(mockQuickInputExecutor.execute).toHaveBeenCalledWith(
          expect.objectContaining({
            defaultValue: 'notes',
          })
        );
      });
    });

    // Note: Testing "notes" exists -> "notes2" requires integration test
    // because Directory.resolveDirectory().exists() is called internally
  });
});
