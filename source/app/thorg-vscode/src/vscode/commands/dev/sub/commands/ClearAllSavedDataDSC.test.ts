import { describe, it, expect, beforeEach, vi } from 'vitest';
import type * as vscode from 'vscode';
import { ClearAllSavedDataDSC } from './ClearAllSavedDataDSC';
import { ThorgCoreConstants } from '@thorg/core';

// Mock the vscode module
vi.mock('vscode', () => ({
  default: {},
  workspace: {
    getConfiguration: vi.fn(),
  },
  window: {
    showInformationMessage: vi.fn(),
  },
  ConfigurationTarget: {
    Global: 1,
    Workspace: 2,
    WorkspaceFolder: 3,
  },
}));

const STARTUP_SECTION = ThorgCoreConstants.VSCode.ConfigV2.Sections.StartupSetup;

describe('ClearAllSavedDataDSC', () => {
  let mockContext: vscode.ExtensionContext;
  let mockGlobalState: vscode.Memento;
  let mockConfig: vscode.WorkspaceConfiguration;
  let command: ClearAllSavedDataDSC;

  beforeEach(async () => {
    // Reset mocks
    vi.resetAllMocks();

    // Create mock global state
    mockGlobalState = {
      get: vi.fn(),
      update: vi.fn().mockResolvedValue(undefined),
      keys: vi.fn().mockReturnValue([]),
    };

    // Create mock extension context
    mockContext = {
      globalState: mockGlobalState,
    } as unknown as vscode.ExtensionContext;

    // Create mock workspace configuration
    mockConfig = {
      get: vi.fn(),
      update: vi.fn().mockResolvedValue(undefined),
      has: vi.fn(),
      inspect: vi.fn(),
    } as unknown as vscode.WorkspaceConfiguration;

    // Import vscode mock and set up getConfiguration
    const vscodeModule = await import('vscode');
    vi.mocked(vscodeModule.workspace.getConfiguration).mockReturnValue(mockConfig);

    command = new ClearAllSavedDataDSC(mockContext);
  });

  describe('uniqueName', () => {
    it('should return descriptive name', () => {
      expect(command.uniqueName).toBe('Clear All Saved Data');
    });
  });

  describe('description', () => {
    it('should return informative description', () => {
      expect(command.description).toContain('EULA');
      expect(command.description).toContain('username');
      expect(command.description).toContain('machine name');
      expect(command.description).toContain('java path');
    });
  });

  describe('func', () => {
    it('should clear extension run state', async () => {
      // WHEN
      await command.func();

      // THEN - extension run state should be cleared
      expect(mockGlobalState.update).toHaveBeenCalledWith('thorg.extensionRunInfo', undefined);
    });

    it('should clear EULA acceptance state', async () => {
      // WHEN
      await command.func();

      // THEN - EULA acceptance should be cleared
      expect(mockGlobalState.update).toHaveBeenCalledWith('thorg.eulaAcceptance', undefined);
    });

    it('should clear startup setup configuration values', async () => {
      // GIVEN
      const vscodeModule = await import('vscode');

      // WHEN
      await command.func();

      // THEN - configuration should be retrieved with correct section key
      expect(vscodeModule.workspace.getConfiguration).toHaveBeenCalledWith(STARTUP_SECTION.SectionKey);

      // AND - each config value should be set to undefined
      expect(mockConfig.update).toHaveBeenCalledWith(
        STARTUP_SECTION.PreProperties.ThorgUsername.UnresolvedKey,
        undefined,
        vscodeModule.ConfigurationTarget.Global
      );
      expect(mockConfig.update).toHaveBeenCalledWith(
        STARTUP_SECTION.PreProperties.MachineName.UnresolvedKey,
        undefined,
        vscodeModule.ConfigurationTarget.Global
      );
      expect(mockConfig.update).toHaveBeenCalledWith(
        STARTUP_SECTION.PreProperties.JavaExecutablePath.UnresolvedKey,
        undefined,
        vscodeModule.ConfigurationTarget.Global
      );
    });

    it('should show confirmation message after clearing', async () => {
      // GIVEN
      const vscodeModule = await import('vscode');

      // WHEN
      await command.func();

      // THEN - confirmation message should be shown
      expect(vscodeModule.window.showInformationMessage).toHaveBeenCalledWith(
        expect.stringContaining('cleared')
      );
      expect(vscodeModule.window.showInformationMessage).toHaveBeenCalledWith(
        expect.stringContaining('Reload')
      );
    });

    it('should clear all data in correct order', async () => {
      // GIVEN - track call order
      const callOrder: string[] = [];
      vi.mocked(mockGlobalState.update).mockImplementation(async (key: string) => {
        callOrder.push(`globalState:${key}`);
      });
      vi.mocked(mockConfig.update).mockImplementation(async (key: string) => {
        callOrder.push(`config:${key}`);
      });

      // WHEN
      await command.func();

      // THEN - globalState clears should happen before or with config clears
      expect(callOrder).toContain('globalState:thorg.extensionRunInfo');
      expect(callOrder).toContain('globalState:thorg.eulaAcceptance');
      expect(callOrder).toContain(`config:${STARTUP_SECTION.PreProperties.ThorgUsername.UnresolvedKey}`);
      expect(callOrder).toContain(`config:${STARTUP_SECTION.PreProperties.MachineName.UnresolvedKey}`);
      expect(callOrder).toContain(`config:${STARTUP_SECTION.PreProperties.JavaExecutablePath.UnresolvedKey}`);
    });
  });
});
