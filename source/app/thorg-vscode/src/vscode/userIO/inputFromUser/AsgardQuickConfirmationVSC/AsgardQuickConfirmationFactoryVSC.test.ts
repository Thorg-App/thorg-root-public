import { describe, it, expect, vi, beforeEach } from 'vitest';
import {
  AsgardQuickPick,
  AsgardQuickPickChoice,
  AsgardQuickPickConfig,
  AsgardQuickPickFactory,
  ConfirmationResult,
} from '@thorg/core-shared';
import { AsgardQuickConfirmationFactoryVSC } from './AsgardQuickConfirmationFactoryVSC';

describe('AsgardQuickConfirmationFactoryVSC', () => {
  let mockQuickPickFactory: AsgardQuickPickFactory;
  let mockQuickPick: AsgardQuickPick<boolean>;
  let capturedConfig: AsgardQuickPickConfig | undefined;
  let capturedChoices: Array<AsgardQuickPickChoice<boolean>> | undefined;

  beforeEach(() => {
    capturedConfig = undefined;
    capturedChoices = undefined;

    mockQuickPick = {
      show: vi.fn(),
      dispose: vi.fn(),
    };

    mockQuickPickFactory = {
      create: vi.fn((_config: AsgardQuickPickConfig) => {
        capturedConfig = _config;
        return mockQuickPick;
      }),
    } as unknown as AsgardQuickPickFactory;
  });

  describe('confirm() - User Selection', () => {
    it('should return CONFIRMED when user selects Yes', async () => {
      // GIVEN
      const factory = new AsgardQuickConfirmationFactoryVSC(mockQuickPickFactory);
      vi.mocked(mockQuickPick.show).mockResolvedValue({ label: 'Yes', data: true });

      // WHEN
      const result = await factory.confirm({ question: 'Delete file?' });

      // THEN
      expect(result).toBe(ConfirmationResult.CONFIRMED);
    });

    it('should return NOT_CONFIRMED when user selects No', async () => {
      // GIVEN
      const factory = new AsgardQuickConfirmationFactoryVSC(mockQuickPickFactory);
      vi.mocked(mockQuickPick.show).mockResolvedValue({ label: 'No', data: false });

      // WHEN
      const result = await factory.confirm({ question: 'Delete file?' });

      // THEN
      expect(result).toBe(ConfirmationResult.NOT_CONFIRMED);
    });

    it('should return NOT_CONFIRMED when user dismisses dialog', async () => {
      // GIVEN
      const factory = new AsgardQuickConfirmationFactoryVSC(mockQuickPickFactory);
      vi.mocked(mockQuickPick.show).mockResolvedValue(null);

      // WHEN
      const result = await factory.confirm({ question: 'Delete file?' });

      // THEN
      expect(result).toBe(ConfirmationResult.NOT_CONFIRMED);
    });
  });

  describe('confirm() - Configuration', () => {
    it('should use default title "Confirm" when title not provided', async () => {
      // GIVEN
      const factory = new AsgardQuickConfirmationFactoryVSC(mockQuickPickFactory);
      vi.mocked(mockQuickPick.show).mockResolvedValue(null);

      // WHEN
      await factory.confirm({ question: 'Delete file?' });

      // THEN
      expect(capturedConfig?.title).toBe('Confirm');
    });

    it('should use custom title when provided', async () => {
      // GIVEN
      const factory = new AsgardQuickConfirmationFactoryVSC(mockQuickPickFactory);
      vi.mocked(mockQuickPick.show).mockResolvedValue(null);

      // WHEN
      await factory.confirm({ question: 'Delete file?', title: 'Delete Confirmation' });

      // THEN
      expect(capturedConfig?.title).toBe('Delete Confirmation');
    });

    it('should use question as placeholder', async () => {
      // GIVEN
      const factory = new AsgardQuickConfirmationFactoryVSC(mockQuickPickFactory);
      vi.mocked(mockQuickPick.show).mockResolvedValue(null);

      // WHEN
      await factory.confirm({ question: 'Are you sure you want to delete this file?' });

      // THEN
      expect(capturedConfig?.placeholder).toBe('Are you sure you want to delete this file?');
    });

    it('should use default labels "Yes" and "No" when not provided', async () => {
      // GIVEN
      const factory = new AsgardQuickConfirmationFactoryVSC(mockQuickPickFactory);
      vi.mocked(mockQuickPick.show).mockImplementation(async (choices) => {
        capturedChoices = choices;
        return null;
      });

      // WHEN
      await factory.confirm({ question: 'Delete file?' });

      // THEN
      expect(capturedChoices).toHaveLength(2);
      expect(capturedChoices?.[0].label).toBe('Yes');
      expect(capturedChoices?.[0].data).toBe(true);
      expect(capturedChoices?.[1].label).toBe('No');
      expect(capturedChoices?.[1].data).toBe(false);
    });

    it('should use custom labels when provided', async () => {
      // GIVEN
      const factory = new AsgardQuickConfirmationFactoryVSC(mockQuickPickFactory);
      vi.mocked(mockQuickPick.show).mockImplementation(async (choices) => {
        capturedChoices = choices;
        return null;
      });

      // WHEN
      await factory.confirm({
        question: 'Delete file?',
        confirmLabel: 'Delete',
        declineLabel: 'Cancel',
      });

      // THEN
      expect(capturedChoices).toHaveLength(2);
      expect(capturedChoices?.[0].label).toBe('Delete');
      expect(capturedChoices?.[1].label).toBe('Cancel');
    });
  });

  describe('confirm() - Resource Management', () => {
    it('should dispose picker after successful selection', async () => {
      // GIVEN
      const factory = new AsgardQuickConfirmationFactoryVSC(mockQuickPickFactory);
      vi.mocked(mockQuickPick.show).mockResolvedValue({ label: 'Yes', data: true });

      // WHEN
      await factory.confirm({ question: 'Delete file?' });

      // THEN
      expect(mockQuickPick.dispose).toHaveBeenCalled();
    });

    it('should dispose picker after dismissal', async () => {
      // GIVEN
      const factory = new AsgardQuickConfirmationFactoryVSC(mockQuickPickFactory);
      vi.mocked(mockQuickPick.show).mockResolvedValue(null);

      // WHEN
      await factory.confirm({ question: 'Delete file?' });

      // THEN
      expect(mockQuickPick.dispose).toHaveBeenCalled();
    });

    it('should dispose picker even if show() throws', async () => {
      // GIVEN
      const factory = new AsgardQuickConfirmationFactoryVSC(mockQuickPickFactory);
      vi.mocked(mockQuickPick.show).mockRejectedValue(new Error('Test error'));

      // WHEN / THEN
      await expect(factory.confirm({ question: 'Delete file?' })).rejects.toThrow('Test error');
      expect(mockQuickPick.dispose).toHaveBeenCalled();
    });
  });

  describe('confirm() - Factory Reusability', () => {
    it('should create new picker for each confirm() call', async () => {
      // GIVEN
      const factory = new AsgardQuickConfirmationFactoryVSC(mockQuickPickFactory);
      vi.mocked(mockQuickPick.show).mockResolvedValue(null);

      // WHEN
      await factory.confirm({ question: 'First question?' });
      await factory.confirm({ question: 'Second question?' });

      // THEN
      expect(mockQuickPickFactory.create).toHaveBeenCalledTimes(2);
    });
  });
});
