import { describe, it, expect, beforeEach, vi } from 'vitest';
import type * as vscode from 'vscode';
import { PendingWalkthroughFlagManager } from './PendingWalkthroughFlagManager';

describe('PendingWalkthroughFlagManager', () => {
  let mockWorkspaceState: vscode.Memento;
  let manager: PendingWalkthroughFlagManager;

  beforeEach(() => {
    mockWorkspaceState = {
      get: vi.fn(),
      update: vi.fn().mockResolvedValue(undefined),
      keys: vi.fn().mockReturnValue([]),
    };

    manager = new PendingWalkthroughFlagManager(mockWorkspaceState);
  });

  describe('setFlag', () => {
    it('GIVEN manager WHEN setFlag called THEN stores true in workspaceState', async () => {
      // WHEN
      await manager.setFlag();

      // THEN
      expect(mockWorkspaceState.update).toHaveBeenCalledWith(
        'thorg.pendingWalkthroughFromInit',
        true
      );
    });
  });

  describe('consumeFlag', () => {
    it('GIVEN no flag set WHEN consumeFlag THEN returns false', async () => {
      // GIVEN - mock returns the default value (second arg to get())
      vi.mocked(mockWorkspaceState.get).mockReturnValue(false);

      // WHEN
      const result = await manager.consumeFlag();

      // THEN
      expect(result).toBe(false);
      expect(mockWorkspaceState.get).toHaveBeenCalledWith(
        'thorg.pendingWalkthroughFromInit',
        false
      );
    });

    it('GIVEN no flag set WHEN consumeFlag THEN does not call update', async () => {
      // GIVEN
      vi.mocked(mockWorkspaceState.get).mockReturnValue(false);

      // WHEN
      await manager.consumeFlag();

      // THEN
      expect(mockWorkspaceState.update).not.toHaveBeenCalled();
    });

    it('GIVEN flag set WHEN consumeFlag THEN returns true', async () => {
      // GIVEN
      vi.mocked(mockWorkspaceState.get).mockReturnValue(true);

      // WHEN
      const result = await manager.consumeFlag();

      // THEN
      expect(result).toBe(true);
    });

    it('GIVEN flag set WHEN consumeFlag THEN clears the flag', async () => {
      // GIVEN
      vi.mocked(mockWorkspaceState.get).mockReturnValue(true);

      // WHEN
      await manager.consumeFlag();

      // THEN
      expect(mockWorkspaceState.update).toHaveBeenCalledWith(
        'thorg.pendingWalkthroughFromInit',
        undefined
      );
    });
  });

  describe('integration scenarios', () => {
    it('GIVEN setFlag called WHEN consumeFlag THEN returns true and clears flag', async () => {
      // GIVEN - simulate flag being set
      vi.mocked(mockWorkspaceState.get).mockReturnValue(true);

      // WHEN
      const result = await manager.consumeFlag();

      // THEN
      expect(result).toBe(true);
      expect(mockWorkspaceState.update).toHaveBeenCalledWith(
        'thorg.pendingWalkthroughFromInit',
        undefined
      );
    });

    it('GIVEN flag consumed WHEN consumeFlag again THEN returns false (idempotent)', async () => {
      // GIVEN - first consumeFlag returns true and clears
      vi.mocked(mockWorkspaceState.get).mockReturnValueOnce(true);
      await manager.consumeFlag();

      // Clear the update mock to track new calls
      vi.mocked(mockWorkspaceState.update).mockClear();

      // GIVEN - after clear, flag is no longer set
      vi.mocked(mockWorkspaceState.get).mockReturnValueOnce(false);

      // WHEN - second consumeFlag
      const result = await manager.consumeFlag();

      // THEN
      expect(result).toBe(false);
      expect(mockWorkspaceState.update).not.toHaveBeenCalled();
    });

    it('GIVEN multiple setFlag calls WHEN consumeFlag THEN only one flag to consume', async () => {
      // GIVEN - multiple setFlag calls (simulating edge case)
      await manager.setFlag();
      await manager.setFlag();
      expect(mockWorkspaceState.update).toHaveBeenCalledTimes(2);

      // Clear mocks
      vi.mocked(mockWorkspaceState.update).mockClear();

      // WHEN - consumeFlag (flag is set)
      vi.mocked(mockWorkspaceState.get).mockReturnValue(true);
      const firstResult = await manager.consumeFlag();

      // THEN
      expect(firstResult).toBe(true);
      expect(mockWorkspaceState.update).toHaveBeenCalledTimes(1);

      // WHEN - second consumeFlag (flag now cleared)
      vi.mocked(mockWorkspaceState.get).mockReturnValue(false);
      vi.mocked(mockWorkspaceState.update).mockClear();
      const secondResult = await manager.consumeFlag();

      // THEN
      expect(secondResult).toBe(false);
      expect(mockWorkspaceState.update).not.toHaveBeenCalled();
    });
  });
});
