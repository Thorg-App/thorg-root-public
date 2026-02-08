import { describe, it, expect, beforeEach, vi } from 'vitest';
import type * as vscode from 'vscode';
import { ExtensionRunManagerVSC } from './ExtensionRunManagerVSC';

describe('ExtensionRunManagerVSC', () => {
  let mockContext: vscode.ExtensionContext;
  let mockGlobalState: vscode.Memento;
  let extensionRunManager: ExtensionRunManagerVSC;

  beforeEach(() => {
    // Create mock global state
    mockGlobalState = {
      get: vi.fn(),
      update: vi.fn().mockResolvedValue(undefined),
      keys: vi.fn().mockReturnValue([]),
    };

    // Create mock extension context
    mockContext = {
      globalState: mockGlobalState,
      extension: {
        packageJSON: {
          version: '1.2.3',
        },
      },
    } as unknown as vscode.ExtensionContext;

    extensionRunManager = new ExtensionRunManagerVSC(mockContext);
  });

  describe('getInfo', () => {
    it('should return first run info when no persisted data exists', async () => {
      // GIVEN - no persisted data (globalState.get returns undefined)
      vi.mocked(mockGlobalState.get).mockReturnValue(undefined);

      // WHEN
      const result = await extensionRunManager.getInfo();

      // THEN
      expect(result).toEqual({
        isFirstRun: true,
        isUpdated: false,
        firstRunVersion: undefined,
        previousVersion: undefined,
        currentVersion: '1.2.3',
      });
      expect(mockGlobalState.get).toHaveBeenCalledWith('thorg.extensionRunInfo');
    });

    it('should return first run info when persisted data has hasRunBefore false', async () => {
      // GIVEN - persisted data exists but hasRunBefore is false
      vi.mocked(mockGlobalState.get).mockReturnValue({
        hasRunBefore: false,
      });

      // WHEN
      const result = await extensionRunManager.getInfo();

      // THEN
      expect(result).toEqual({
        isFirstRun: true,
        isUpdated: false,
        firstRunVersion: undefined,
        previousVersion: undefined,
        currentVersion: '1.2.3',
      });
    });

    it('should return updated info when version has changed', async () => {
      // GIVEN - persisted data with different version
      vi.mocked(mockGlobalState.get).mockReturnValue({
        hasRunBefore: true,
        firstRunVersion: '1.0.0',
        lastRunVersion: '1.1.0',
      });

      // WHEN
      const result = await extensionRunManager.getInfo();

      // THEN
      expect(result).toEqual({
        isFirstRun: false,
        isUpdated: true,
        firstRunVersion: '1.0.0',
        previousVersion: '1.1.0',
        currentVersion: '1.2.3',
      });
    });

    it('should return not updated info when version is same', async () => {
      // GIVEN - persisted data with same version
      vi.mocked(mockGlobalState.get).mockReturnValue({
        hasRunBefore: true,
        firstRunVersion: '1.0.0',
        lastRunVersion: '1.2.3',
      });

      // WHEN
      const result = await extensionRunManager.getInfo();

      // THEN
      expect(result).toEqual({
        isFirstRun: false,
        isUpdated: false,
        firstRunVersion: '1.0.0',
        previousVersion: '1.2.3',
        currentVersion: '1.2.3',
      });
    });
  });

  describe('markAsRun', () => {
    it('should create new persisted data on first run', async () => {
      // GIVEN - no persisted data exists
      vi.mocked(mockGlobalState.get).mockReturnValue(undefined);

      // WHEN
      await extensionRunManager.markAsRun();

      // THEN
      expect(mockGlobalState.update).toHaveBeenCalledWith('thorg.extensionRunInfo', {
        hasRunBefore: true,
        firstRunVersion: '1.2.3',
        lastRunVersion: '1.2.3',
      });
    });

    it('should create new persisted data when hasRunBefore is false', async () => {
      // GIVEN - persisted data exists but hasRunBefore is false
      vi.mocked(mockGlobalState.get).mockReturnValue({
        hasRunBefore: false,
      });

      // WHEN
      await extensionRunManager.markAsRun();

      // THEN
      expect(mockGlobalState.update).toHaveBeenCalledWith('thorg.extensionRunInfo', {
        hasRunBefore: true,
        firstRunVersion: '1.2.3',
        lastRunVersion: '1.2.3',
      });
    });

    it('should update lastRunVersion when already run before', async () => {
      // GIVEN - persisted data exists with hasRunBefore true
      const existingData = {
        hasRunBefore: true,
        firstRunVersion: '1.0.0',
        lastRunVersion: '1.1.0',
      };
      vi.mocked(mockGlobalState.get).mockReturnValue(existingData);

      // WHEN
      await extensionRunManager.markAsRun();

      // THEN
      expect(mockGlobalState.update).toHaveBeenCalledWith('thorg.extensionRunInfo', {
        hasRunBefore: true,
        firstRunVersion: '1.0.0',
        lastRunVersion: '1.2.3',
      });
    });

    it('should preserve firstRunVersion when updating lastRunVersion', async () => {
      // GIVEN - persisted data with specific firstRunVersion
      const existingData = {
        hasRunBefore: true,
        firstRunVersion: '0.8.5',
        lastRunVersion: '1.0.0',
      };
      vi.mocked(mockGlobalState.get).mockReturnValue(existingData);

      // WHEN
      await extensionRunManager.markAsRun();

      // THEN
      expect(mockGlobalState.update).toHaveBeenCalledWith('thorg.extensionRunInfo', {
        hasRunBefore: true,
        firstRunVersion: '0.8.5',
        lastRunVersion: '1.2.3',
      });
    });
  });

  describe('reset', () => {
    it('should clear persisted data', async () => {
      // WHEN
      await extensionRunManager.reset();

      // THEN
      expect(mockGlobalState.update).toHaveBeenCalledWith('thorg.extensionRunInfo', undefined);
    });
  });

  describe('integration scenarios', () => {
    it('should handle complete first run lifecycle', async () => {
      // GIVEN - fresh extension install
      vi.mocked(mockGlobalState.get).mockReturnValue(undefined);

      // WHEN - get info before marking as run
      const infoBeforeRun = await extensionRunManager.getInfo();

      // THEN - should be first run
      expect(infoBeforeRun.isFirstRun).toBe(true);
      expect(infoBeforeRun.isUpdated).toBe(false);
      expect(infoBeforeRun.firstRunVersion).toBeUndefined();
      expect(infoBeforeRun.previousVersion).toBeUndefined();
      expect(infoBeforeRun.currentVersion).toBe('1.2.3');

      // WHEN - mark as run
      await extensionRunManager.markAsRun();

      // THEN - state should be updated
      expect(mockGlobalState.update).toHaveBeenCalledWith('thorg.extensionRunInfo', {
        hasRunBefore: true,
        firstRunVersion: '1.2.3',
        lastRunVersion: '1.2.3',
      });

      // GIVEN - simulate the persisted state after markAsRun
      vi.mocked(mockGlobalState.get).mockReturnValue({
        hasRunBefore: true,
        firstRunVersion: '1.2.3',
        lastRunVersion: '1.2.3',
      });

      // WHEN - get info after marking as run
      const infoAfterRun = await extensionRunManager.getInfo();

      // THEN - should no longer be first run
      expect(infoAfterRun.isFirstRun).toBe(false);
      expect(infoAfterRun.isUpdated).toBe(false);
      expect(infoAfterRun.firstRunVersion).toBe('1.2.3');
      expect(infoAfterRun.previousVersion).toBe('1.2.3');
      expect(infoAfterRun.currentVersion).toBe('1.2.3');
    });

    it('should handle version update lifecycle', async () => {
      // GIVEN - extension has run before with older version
      vi.mocked(mockGlobalState.get).mockReturnValue({
        hasRunBefore: true,
        firstRunVersion: '1.0.0',
        lastRunVersion: '1.1.0',
      });

      // WHEN - get info (current version is 1.2.3)
      const info = await extensionRunManager.getInfo();

      // THEN - should detect update
      expect(info.isFirstRun).toBe(false);
      expect(info.isUpdated).toBe(true);
      expect(info.firstRunVersion).toBe('1.0.0');
      expect(info.previousVersion).toBe('1.1.0');
      expect(info.currentVersion).toBe('1.2.3');

      // WHEN - mark as run after update
      await extensionRunManager.markAsRun();

      // THEN - should update lastRunVersion but preserve firstRunVersion
      expect(mockGlobalState.update).toHaveBeenCalledWith('thorg.extensionRunInfo', {
        hasRunBefore: true,
        firstRunVersion: '1.0.0',
        lastRunVersion: '1.2.3',
      });
    });

    it('should handle reset and subsequent first run', async () => {
      // GIVEN - extension has run before
      vi.mocked(mockGlobalState.get).mockReturnValue({
        hasRunBefore: true,
        firstRunVersion: '1.0.0',
        lastRunVersion: '1.2.3',
      });

      // WHEN - reset
      await extensionRunManager.reset();

      // THEN - state should be cleared
      expect(mockGlobalState.update).toHaveBeenCalledWith('thorg.extensionRunInfo', undefined);

      // GIVEN - simulate cleared state
      vi.mocked(mockGlobalState.get).mockReturnValue(undefined);

      // WHEN - get info after reset
      const info = await extensionRunManager.getInfo();

      // THEN - should be like first run again
      expect(info.isFirstRun).toBe(true);
      expect(info.isUpdated).toBe(false);
      expect(info.firstRunVersion).toBeUndefined();
      expect(info.previousVersion).toBeUndefined();
      expect(info.currentVersion).toBe('1.2.3');
    });
  });
});
