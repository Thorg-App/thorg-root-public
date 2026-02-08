import { describe, it, expect, beforeEach, vi } from 'vitest';
import type * as vscode from 'vscode';
import { EulaAcceptanceManagerVSC } from './EulaAcceptanceManagerVSC';

describe('EulaAcceptanceManagerVSC', () => {
  let mockContext: vscode.ExtensionContext;
  let mockGlobalState: vscode.Memento;
  let eulaManager: EulaAcceptanceManagerVSC;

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
    } as unknown as vscode.ExtensionContext;

    eulaManager = new EulaAcceptanceManagerVSC(mockContext);
  });

  describe('getState', () => {
    it('should return not accepted state when no persisted data exists', async () => {
      // GIVEN - no persisted data (globalState.get returns undefined)
      vi.mocked(mockGlobalState.get).mockReturnValue(undefined);

      // WHEN
      const result = await eulaManager.getState();

      // THEN
      expect(result).toEqual({
        hasAccepted: false,
        acceptedVersion: undefined,
        acceptedAt: undefined,
      });
      expect(mockGlobalState.get).toHaveBeenCalledWith('thorg.eulaAcceptance');
    });

    it('should return not accepted state when persisted data has hasAccepted false', async () => {
      // GIVEN - persisted data exists but hasAccepted is false
      vi.mocked(mockGlobalState.get).mockReturnValue({
        hasAccepted: false,
      });

      // WHEN
      const result = await eulaManager.getState();

      // THEN
      expect(result).toEqual({
        hasAccepted: false,
        acceptedVersion: undefined,
        acceptedAt: undefined,
      });
    });

    it('should return accepted state with version and timestamp', async () => {
      // GIVEN - persisted data with accepted EULA
      const acceptedAt = '2025-10-14T12:00:00.000Z';
      vi.mocked(mockGlobalState.get).mockReturnValue({
        hasAccepted: true,
        acceptedVersion: '1.0.0',
        acceptedAt,
      });

      // WHEN
      const result = await eulaManager.getState();

      // THEN
      expect(result).toEqual({
        hasAccepted: true,
        acceptedVersion: '1.0.0',
        acceptedAt,
      });
    });

    it('should handle persisted data with different EULA version', async () => {
      // GIVEN - persisted data with EULA version 2.0.0
      const acceptedAt = '2025-10-15T10:30:00.000Z';
      vi.mocked(mockGlobalState.get).mockReturnValue({
        hasAccepted: true,
        acceptedVersion: '2.0.0',
        acceptedAt,
      });

      // WHEN
      const result = await eulaManager.getState();

      // THEN
      expect(result).toEqual({
        hasAccepted: true,
        acceptedVersion: '2.0.0',
        acceptedAt,
      });
    });
  });

  describe('markAsAccepted', () => {
    it('should store acceptance for version 1.0.0', async () => {
      // GIVEN - no prior acceptance
      const beforeTimestamp = Date.now();

      // WHEN
      await eulaManager.markAsAccepted('1.0.0');

      // THEN
      const afterTimestamp = Date.now();
      expect(mockGlobalState.update).toHaveBeenCalledWith('thorg.eulaAcceptance', {
        hasAccepted: true,
        acceptedVersion: '1.0.0',
        acceptedAt: expect.any(String),
      });

      // Verify timestamp is in ISO format and within reasonable range
      const calledWith = vi.mocked(mockGlobalState.update).mock.calls[0][1] as any;
      const timestamp = new Date(calledWith.acceptedAt).getTime();
      expect(timestamp).toBeGreaterThanOrEqual(beforeTimestamp);
      expect(timestamp).toBeLessThanOrEqual(afterTimestamp);
    });

    it('should store acceptance for version 2.5.3', async () => {
      // GIVEN - different EULA version
      const beforeTimestamp = Date.now();

      // WHEN
      await eulaManager.markAsAccepted('2.5.3');

      // THEN
      const afterTimestamp = Date.now();
      expect(mockGlobalState.update).toHaveBeenCalledWith('thorg.eulaAcceptance', {
        hasAccepted: true,
        acceptedVersion: '2.5.3',
        acceptedAt: expect.any(String),
      });

      // Verify timestamp is valid
      const calledWith = vi.mocked(mockGlobalState.update).mock.calls[0][1] as any;
      const timestamp = new Date(calledWith.acceptedAt).getTime();
      expect(timestamp).toBeGreaterThanOrEqual(beforeTimestamp);
      expect(timestamp).toBeLessThanOrEqual(afterTimestamp);
    });

    it('should overwrite previous acceptance when marking new version as accepted', async () => {
      // GIVEN - user had previously accepted version 1.0.0
      vi.mocked(mockGlobalState.get).mockReturnValue({
        hasAccepted: true,
        acceptedVersion: '1.0.0',
        acceptedAt: '2025-10-14T12:00:00.000Z',
      });

      // WHEN - user accepts version 2.0.0
      await eulaManager.markAsAccepted('2.0.0');

      // THEN - should overwrite with new version and timestamp
      expect(mockGlobalState.update).toHaveBeenCalledWith('thorg.eulaAcceptance', {
        hasAccepted: true,
        acceptedVersion: '2.0.0',
        acceptedAt: expect.any(String),
      });
    });
  });

  describe('reset', () => {
    it('should clear persisted data', async () => {
      // WHEN
      await eulaManager.reset();

      // THEN
      expect(mockGlobalState.update).toHaveBeenCalledWith('thorg.eulaAcceptance', undefined);
    });
  });

  describe('date-based versioning', () => {
    it('should store acceptance for date-based version YYYY-MM-DD', async () => {
      // GIVEN - date-based version format
      const dateVersion = '2025-09-02';
      const beforeTimestamp = Date.now();

      // WHEN
      await eulaManager.markAsAccepted(dateVersion);

      // THEN
      const afterTimestamp = Date.now();
      expect(mockGlobalState.update).toHaveBeenCalledWith('thorg.eulaAcceptance', {
        hasAccepted: true,
        acceptedVersion: dateVersion,
        acceptedAt: expect.any(String),
      });

      // Verify timestamp is valid
      const calledWith = vi.mocked(mockGlobalState.update).mock.calls[0][1] as any;
      const timestamp = new Date(calledWith.acceptedAt).getTime();
      expect(timestamp).toBeGreaterThanOrEqual(beforeTimestamp);
      expect(timestamp).toBeLessThanOrEqual(afterTimestamp);
    });

    it('should retrieve persisted date-based version', async () => {
      // GIVEN - persisted data with date-based version
      const dateVersion = '2025-09-02';
      const acceptedAt = '2025-10-14T12:00:00.000Z';
      vi.mocked(mockGlobalState.get).mockReturnValue({
        hasAccepted: true,
        acceptedVersion: dateVersion,
        acceptedAt,
      });

      // WHEN
      const result = await eulaManager.getState();

      // THEN
      expect(result).toEqual({
        hasAccepted: true,
        acceptedVersion: dateVersion,
        acceptedAt,
      });
    });

    it('should handle date-based version update requiring re-acceptance', async () => {
      // GIVEN - user accepted old date-based version
      const oldDateVersion = '2025-09-02';
      vi.mocked(mockGlobalState.get).mockReturnValue({
        hasAccepted: true,
        acceptedVersion: oldDateVersion,
        acceptedAt: '2025-10-14T12:00:00.000Z',
      });

      // WHEN - get state (application now requires newer date version)
      const state = await eulaManager.getState();

      // THEN - shows old date version accepted
      expect(state.hasAccepted).toBe(true);
      expect(state.acceptedVersion).toBe(oldDateVersion);

      // Application logic would detect version mismatch
      const currentEulaVersion = '2025-10-15';
      const requiresReAcceptance = state.acceptedVersion !== currentEulaVersion;
      expect(requiresReAcceptance).toBe(true);

      // WHEN - user accepts new date-based EULA version
      await eulaManager.markAsAccepted(currentEulaVersion);

      // THEN - should update to new date version
      expect(mockGlobalState.update).toHaveBeenCalledWith('thorg.eulaAcceptance', {
        hasAccepted: true,
        acceptedVersion: currentEulaVersion,
        acceptedAt: expect.any(String),
      });

      // GIVEN - simulate the updated persisted state
      const newAcceptedAt = new Date().toISOString();
      vi.mocked(mockGlobalState.get).mockReturnValue({
        hasAccepted: true,
        acceptedVersion: currentEulaVersion,
        acceptedAt: newAcceptedAt,
      });

      // WHEN - get state after re-acceptance
      const updatedState = await eulaManager.getState();

      // THEN - should reflect new date-based acceptance
      expect(updatedState.hasAccepted).toBe(true);
      expect(updatedState.acceptedVersion).toBe(currentEulaVersion);
      expect(updatedState.acceptedAt).toBe(newAcceptedAt);
    });

    it('should handle mixed version formats (semantic and date-based)', async () => {
      // GIVEN - user had accepted semantic version
      vi.mocked(mockGlobalState.get).mockReturnValue({
        hasAccepted: true,
        acceptedVersion: '1.0.0',
        acceptedAt: '2025-09-01T12:00:00.000Z',
      });

      // WHEN - application switches to date-based versioning
      const dateBasedVersion = '2025-09-02';
      await eulaManager.markAsAccepted(dateBasedVersion);

      // THEN - should update to date-based version
      expect(mockGlobalState.update).toHaveBeenCalledWith('thorg.eulaAcceptance', {
        hasAccepted: true,
        acceptedVersion: dateBasedVersion,
        acceptedAt: expect.any(String),
      });

      // GIVEN - simulate persisted date-based version
      const acceptedAt = new Date().toISOString();
      vi.mocked(mockGlobalState.get).mockReturnValue({
        hasAccepted: true,
        acceptedVersion: dateBasedVersion,
        acceptedAt,
      });

      // WHEN - get state
      const state = await eulaManager.getState();

      // THEN - should return date-based version
      expect(state.hasAccepted).toBe(true);
      expect(state.acceptedVersion).toBe(dateBasedVersion);
      expect(state.acceptedAt).toBe(acceptedAt);
    });

    it('should handle date-based version acceptance check matching current version', async () => {
      // GIVEN - user has accepted current date-based EULA version
      const currentEulaVersion = '2025-09-02';
      vi.mocked(mockGlobalState.get).mockReturnValue({
        hasAccepted: true,
        acceptedVersion: currentEulaVersion,
        acceptedAt: '2025-10-14T12:00:00.000Z',
      });

      // WHEN - get state
      const state = await eulaManager.getState();

      // THEN - acceptance matches current date-based version
      expect(state.hasAccepted).toBe(true);
      expect(state.acceptedVersion).toBe(currentEulaVersion);

      // Application logic would skip prompting
      const requiresAcceptance = state.acceptedVersion !== currentEulaVersion;
      expect(requiresAcceptance).toBe(false);
    });
  });

  describe('integration scenarios', () => {
    it('should handle complete first acceptance lifecycle', async () => {
      // GIVEN - fresh install with no prior acceptance
      vi.mocked(mockGlobalState.get).mockReturnValue(undefined);

      // WHEN - get state before acceptance
      const stateBeforeAcceptance = await eulaManager.getState();

      // THEN - should not be accepted
      expect(stateBeforeAcceptance.hasAccepted).toBe(false);
      expect(stateBeforeAcceptance.acceptedVersion).toBeUndefined();
      expect(stateBeforeAcceptance.acceptedAt).toBeUndefined();

      // WHEN - mark as accepted
      await eulaManager.markAsAccepted('1.0.0');

      // THEN - state should be updated
      expect(mockGlobalState.update).toHaveBeenCalledWith('thorg.eulaAcceptance', {
        hasAccepted: true,
        acceptedVersion: '1.0.0',
        acceptedAt: expect.any(String),
      });

      // GIVEN - simulate the persisted state after markAsAccepted
      const acceptedAt = new Date().toISOString();
      vi.mocked(mockGlobalState.get).mockReturnValue({
        hasAccepted: true,
        acceptedVersion: '1.0.0',
        acceptedAt,
      });

      // WHEN - get state after acceptance
      const stateAfterAcceptance = await eulaManager.getState();

      // THEN - should show accepted
      expect(stateAfterAcceptance.hasAccepted).toBe(true);
      expect(stateAfterAcceptance.acceptedVersion).toBe('1.0.0');
      expect(stateAfterAcceptance.acceptedAt).toBe(acceptedAt);
    });

    it('should handle EULA version update requiring re-acceptance', async () => {
      // GIVEN - user accepted version 1.0.0
      vi.mocked(mockGlobalState.get).mockReturnValue({
        hasAccepted: true,
        acceptedVersion: '1.0.0',
        acceptedAt: '2025-10-14T12:00:00.000Z',
      });

      // WHEN - get state (application now requires version 2.0.0)
      const state = await eulaManager.getState();

      // THEN - shows old version accepted
      expect(state.hasAccepted).toBe(true);
      expect(state.acceptedVersion).toBe('1.0.0');

      // Application logic would detect version mismatch and prompt user
      const currentEulaVersion = '2.0.0';
      const requiresReAcceptance = state.acceptedVersion !== currentEulaVersion;
      expect(requiresReAcceptance).toBe(true);

      // WHEN - user accepts new EULA version
      await eulaManager.markAsAccepted('2.0.0');

      // THEN - should update to new version
      expect(mockGlobalState.update).toHaveBeenCalledWith('thorg.eulaAcceptance', {
        hasAccepted: true,
        acceptedVersion: '2.0.0',
        acceptedAt: expect.any(String),
      });

      // GIVEN - simulate the updated persisted state
      const newAcceptedAt = new Date().toISOString();
      vi.mocked(mockGlobalState.get).mockReturnValue({
        hasAccepted: true,
        acceptedVersion: '2.0.0',
        acceptedAt: newAcceptedAt,
      });

      // WHEN - get state after re-acceptance
      const updatedState = await eulaManager.getState();

      // THEN - should reflect new acceptance
      expect(updatedState.hasAccepted).toBe(true);
      expect(updatedState.acceptedVersion).toBe('2.0.0');
      expect(updatedState.acceptedAt).toBe(newAcceptedAt);
    });

    it('should handle reset and subsequent re-acceptance', async () => {
      // GIVEN - user has accepted EULA
      vi.mocked(mockGlobalState.get).mockReturnValue({
        hasAccepted: true,
        acceptedVersion: '1.0.0',
        acceptedAt: '2025-10-14T12:00:00.000Z',
      });

      // WHEN - reset
      await eulaManager.reset();

      // THEN - state should be cleared
      expect(mockGlobalState.update).toHaveBeenCalledWith('thorg.eulaAcceptance', undefined);

      // GIVEN - simulate cleared state
      vi.mocked(mockGlobalState.get).mockReturnValue(undefined);

      // WHEN - get state after reset
      const state = await eulaManager.getState();

      // THEN - should show not accepted
      expect(state.hasAccepted).toBe(false);
      expect(state.acceptedVersion).toBeUndefined();
      expect(state.acceptedAt).toBeUndefined();

      // WHEN - user accepts EULA again
      await eulaManager.markAsAccepted('1.0.0');

      // THEN - should store fresh acceptance
      expect(mockGlobalState.update).toHaveBeenCalledWith('thorg.eulaAcceptance', {
        hasAccepted: true,
        acceptedVersion: '1.0.0',
        acceptedAt: expect.any(String),
      });
    });

    it('should handle acceptance check matching current version', async () => {
      // GIVEN - user has accepted current EULA version
      const currentEulaVersion = '1.0.0';
      vi.mocked(mockGlobalState.get).mockReturnValue({
        hasAccepted: true,
        acceptedVersion: currentEulaVersion,
        acceptedAt: '2025-10-14T12:00:00.000Z',
      });

      // WHEN - get state
      const state = await eulaManager.getState();

      // THEN - acceptance matches current version
      expect(state.hasAccepted).toBe(true);
      expect(state.acceptedVersion).toBe(currentEulaVersion);

      // Application logic would skip prompting
      const requiresAcceptance = state.acceptedVersion !== currentEulaVersion;
      expect(requiresAcceptance).toBe(false);
    });
  });
});
