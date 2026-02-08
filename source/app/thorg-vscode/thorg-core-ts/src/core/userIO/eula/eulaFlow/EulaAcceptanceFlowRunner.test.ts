import { describe, it, expect, beforeEach, vi } from 'vitest';
import { EulaAcceptanceFlowRunner } from './EulaAcceptanceFlowRunner';
import { EulaAcceptanceManager } from '../acceptanceManager/EulaAcceptanceManager';
import { EulaVersionProvider } from '../version/EulaVersionProvider';
import { EulaVersion } from '../version/EulaVersion';
import { EulaPresenter } from './EulaPresenter';
import { EulaAcceptancePrompt } from './EulaAcceptancePrompt';
import { UserNotifierL0, NoOpUserNotifier, NoOpOutFactory } from '@thorg/core-shared';

describe('EulaAcceptanceFlowRunner', () => {
  let mockEulaAcceptanceManager: EulaAcceptanceManager;
  let mockEulaVersionProvider: EulaVersionProvider;
  let mockEulaPresenter: EulaPresenter;
  let mockEulaAcceptancePrompt: EulaAcceptancePrompt;
  let mockUserNotifierL0: UserNotifierL0;
  let runner: EulaAcceptanceFlowRunner;

  const currentVersion = EulaVersion.fromString('2025-09-02');
  const oldVersion = EulaVersion.fromString('2025-09-01');

  beforeEach(() => {
    // Create mocks
    mockEulaAcceptanceManager = {
      getState: vi.fn(),
      markAsAccepted: vi.fn().mockResolvedValue(undefined),
      reset: vi.fn(),
    };

    mockEulaVersionProvider = {
      getCurrentVersion: vi.fn().mockResolvedValue(currentVersion),
    };

    mockEulaPresenter = {
      showEula: vi.fn().mockResolvedValue(undefined),
    };

    mockEulaAcceptancePrompt = {
      promptForAcceptance: vi.fn(),
    };

    mockUserNotifierL0 = new NoOpUserNotifier();
    vi.spyOn(mockUserNotifierL0, 'showErrorMessageRaw');

    runner = new EulaAcceptanceFlowRunner(
      mockEulaAcceptanceManager,
      mockEulaVersionProvider,
      mockEulaPresenter,
      mockEulaAcceptancePrompt,
      mockUserNotifierL0,
      NoOpOutFactory.INSTANCE
    );
  });

  describe('performEulaAcceptanceIfNeeded', () => {
    it('should return accepted if user already accepted current version', async () => {
      // GIVEN - user already accepted current version
      vi.mocked(mockEulaAcceptanceManager.getState).mockResolvedValue({
        hasAccepted: true,
        acceptedVersion: EulaVersion.toString(currentVersion),
        acceptedAt: '2025-10-14T12:00:00.000Z',
      });

      // WHEN
      const result = await runner.performEulaAcceptanceIfNeeded();

      // THEN
      expect(result.isAccepted).toBe(true);
      expect(mockEulaPresenter.showEula).not.toHaveBeenCalled();
      expect(mockEulaAcceptancePrompt.promptForAcceptance).not.toHaveBeenCalled();
    });

    it('should prompt for acceptance if user never accepted', async () => {
      // GIVEN - user never accepted
      vi.mocked(mockEulaAcceptanceManager.getState).mockResolvedValue({
        hasAccepted: false,
        acceptedVersion: undefined,
        acceptedAt: undefined,
      });
      vi.mocked(mockEulaAcceptancePrompt.promptForAcceptance).mockResolvedValue(true);

      // WHEN
      const result = await runner.performEulaAcceptanceIfNeeded();

      // THEN
      expect(result.isAccepted).toBe(true);
      expect(mockEulaPresenter.showEula).toHaveBeenCalledWith(currentVersion, undefined);
      expect(mockEulaAcceptancePrompt.promptForAcceptance).toHaveBeenCalledWith(currentVersion, undefined);
      expect(mockEulaAcceptanceManager.markAsAccepted).toHaveBeenCalledWith(EulaVersion.toString(currentVersion));
    });

    it('should prompt for acceptance if user accepted old version', async () => {
      // GIVEN - user accepted old version
      vi.mocked(mockEulaAcceptanceManager.getState).mockResolvedValue({
        hasAccepted: true,
        acceptedVersion: EulaVersion.toString(oldVersion),
        acceptedAt: '2025-09-01T12:00:00.000Z',
      });
      vi.mocked(mockEulaAcceptancePrompt.promptForAcceptance).mockResolvedValue(true);

      // WHEN
      const result = await runner.performEulaAcceptanceIfNeeded();

      // THEN
      expect(result.isAccepted).toBe(true);
      expect(mockEulaPresenter.showEula).toHaveBeenCalledWith(currentVersion, oldVersion);
      expect(mockEulaAcceptancePrompt.promptForAcceptance).toHaveBeenCalledWith(currentVersion, oldVersion);
      expect(mockEulaAcceptanceManager.markAsAccepted).toHaveBeenCalledWith(EulaVersion.toString(currentVersion));
    });

    it('should return rejected if user rejects', async () => {
      // GIVEN - user never accepted, and will reject
      vi.mocked(mockEulaAcceptanceManager.getState).mockResolvedValue({
        hasAccepted: false,
        acceptedVersion: undefined,
        acceptedAt: undefined,
      });
      vi.mocked(mockEulaAcceptancePrompt.promptForAcceptance).mockResolvedValue(false);

      // WHEN
      const result = await runner.performEulaAcceptanceIfNeeded();

      // THEN
      expect(result.isAccepted).toBe(false);
      expect(mockEulaAcceptanceManager.markAsAccepted).not.toHaveBeenCalled();
    });

    it('should handle error in version provider and return rejected', async () => {
      // GIVEN - version provider throws error
      vi.mocked(mockEulaVersionProvider.getCurrentVersion).mockRejectedValue(new Error('File not found'));

      // WHEN
      const result = await runner.performEulaAcceptanceIfNeeded();

      // THEN
      expect(result.isAccepted).toBe(false);
      expect(mockUserNotifierL0.showErrorMessageRaw).toHaveBeenCalled();
    });

    it('should handle error in presenter and return rejected', async () => {
      // GIVEN - presenter throws error
      vi.mocked(mockEulaAcceptanceManager.getState).mockResolvedValue({
        hasAccepted: false,
        acceptedVersion: undefined,
        acceptedAt: undefined,
      });
      vi.mocked(mockEulaPresenter.showEula).mockRejectedValue(new Error('Cannot open file'));

      // WHEN
      const result = await runner.performEulaAcceptanceIfNeeded();

      // THEN
      expect(result.isAccepted).toBe(false);
      expect(mockUserNotifierL0.showErrorMessageRaw).toHaveBeenCalled();
    });

    it('should handle error in acceptance manager and return rejected', async () => {
      // GIVEN - acceptance manager throws error
      vi.mocked(mockEulaAcceptanceManager.getState).mockRejectedValue(new Error('Storage error'));

      // WHEN
      const result = await runner.performEulaAcceptanceIfNeeded();

      // THEN
      expect(result.isAccepted).toBe(false);
      expect(mockUserNotifierL0.showErrorMessageRaw).toHaveBeenCalled();
    });
  });
});
