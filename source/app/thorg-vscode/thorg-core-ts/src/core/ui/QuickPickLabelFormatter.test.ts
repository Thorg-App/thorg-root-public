import { describe, it, expect, vi, beforeEach } from 'vitest';
import { QuickPickLabelFormatter } from './QuickPickLabelFormatter';
import { ConfigManagerL1 } from '../configuration';

describe('QuickPickLabelFormatter', () => {
  let formatter: QuickPickLabelFormatter;
  let mockConfigManager: ConfigManagerL1;

  beforeEach(() => {
    mockConfigManager = {
      getMaxLengthForQuickPickLabel: vi.fn(),
    } as unknown as ConfigManagerL1;

    formatter = new QuickPickLabelFormatter(mockConfigManager);
  });

  describe('formatVaultLabel', () => {
    describe('GIVEN name and path fit within limit', () => {
      it('THEN returns full label without truncation', async () => {
        // name (5) + " - " (3) + path (10) = 18 chars, limit = 50
        vi.mocked(mockConfigManager.getMaxLengthForQuickPickLabel).mockResolvedValue(50);

        const result = await formatter.formatVaultLabel('vault', '/home/path');

        expect(result).toBe('vault - /home/path');
      });
    });

    describe('GIVEN path is exactly at available space', () => {
      it('THEN returns full label without truncation', async () => {
        // "test" (4) + " - " (3) + path, limit = 17 -> available for path = 10
        vi.mocked(mockConfigManager.getMaxLengthForQuickPickLabel).mockResolvedValue(17);

        const result = await formatter.formatVaultLabel('test', '/path/here');

        expect(result).toBe('test - /path/here');
      });
    });

    describe('GIVEN long path exceeds available space', () => {
      it('THEN truncates path from front with ellipsis', async () => {
        // "vault" (5) + " - " (3) = 8 fixed, limit = 20 -> 12 available for path
        // Path "/home/user/workspace/project" = 29 chars, needs truncation
        // With ellipsis (3 chars), we can fit 9 chars from the end of the path
        // Last 9 chars of "/home/user/workspace/project" = "e/project"
        vi.mocked(mockConfigManager.getMaxLengthForQuickPickLabel).mockResolvedValue(20);

        const result = await formatter.formatVaultLabel('vault', '/home/user/workspace/project');

        // Available = 12, truncated from front means "..." (3) + last 9 chars = "e/project"
        expect(result).toBe('vault - ...e/project');
        expect(result.length).toBe(20);
      });
    });

    describe('GIVEN very long name leaves minimal space for path', () => {
      it('THEN still provides minimum truncated path', async () => {
        // Long name with minimal space remaining
        // "verylongname" (12) + " - " (3) = 15 fixed, limit = 18 -> 3 available for path
        // Minimum is 4 to show at least "..." + 1 char
        vi.mocked(mockConfigManager.getMaxLengthForQuickPickLabel).mockResolvedValue(18);

        const result = await formatter.formatVaultLabel('verylongname', '/path/to/something');

        // With available = 3, but we ensure minimum of 4: "..." (3) + 1 char
        expect(result).toContain('verylongname - ');
        expect(result).toContain('...');
      });
    });

    describe('GIVEN empty path', () => {
      it('THEN returns label with just name and separator', async () => {
        vi.mocked(mockConfigManager.getMaxLengthForQuickPickLabel).mockResolvedValue(50);

        const result = await formatter.formatVaultLabel('vault', '');

        expect(result).toBe('vault - ');
      });
    });

    describe('GIVEN short path within generous limit', () => {
      it('THEN shows full path', async () => {
        vi.mocked(mockConfigManager.getMaxLengthForQuickPickLabel).mockResolvedValue(100);

        const result = await formatter.formatVaultLabel('my-vault', '/Users/dev/projects');

        expect(result).toBe('my-vault - /Users/dev/projects');
      });
    });
  });
});
