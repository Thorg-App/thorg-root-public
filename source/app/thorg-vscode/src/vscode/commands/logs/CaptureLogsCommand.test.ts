import { describe, it, expect, vi } from 'vitest';
import { CaptureLogsCommand } from './CaptureLogsCommand';
import { NoOpOutFactory } from '@thorg/core-shared';

// Mock vscode module to provide version property
vi.mock('vscode', () => ({
  version: '1.85.0'
}));

describe('CaptureLogsCommand', () => {
  describe('Command metadata', () => {
    it('should have correct command ID', () => {
      // GIVEN
      const command = createTestCommand();

      // THEN
      expect(command.id).toBe('thorg.logs.capture.combined.recent');
    });
  });

  describe('calculateDateRange', () => {
    it('should calculate range for relative time (5 minutes)', () => {
      // GIVEN
      const command = createTestCommand();
      const nowMock = 1700000000000;
      vi.spyOn(Date, 'now').mockReturnValue(nowMock);

      // WHEN
      const result = (command as any).calculateDateRange({
        type: 'relative',
        minutes: 5
      });

      // THEN
      expect(result.endMillis.millis).toBe(nowMock);
      expect(result.startMillis.millis).toBe(nowMock - 5 * 60 * 1000);

      vi.restoreAllMocks();
    });

    it('should calculate range for relative time (2 hours)', () => {
      // GIVEN
      const command = createTestCommand();
      const nowMock = 1700000000000;
      vi.spyOn(Date, 'now').mockReturnValue(nowMock);

      // WHEN
      const result = (command as any).calculateDateRange({
        type: 'relative',
        minutes: 120
      });

      // THEN
      expect(result.endMillis.millis).toBe(nowMock);
      expect(result.startMillis.millis).toBe(nowMock - 120 * 60 * 1000);

      vi.restoreAllMocks();
    });

    it('should use exact start time for "Since activation"', () => {
      // GIVEN
      const command = createTestCommand();
      const nowMock = 1700000000000;
      const activationTime = 1700000000000 - 7 * 60 * 1000; // 7 minutes ago
      vi.spyOn(Date, 'now').mockReturnValue(nowMock);

      // WHEN
      const result = (command as any).calculateDateRange({
        type: 'exact',
        startTime: { millis: activationTime }
      });

      // THEN
      expect(result.endMillis.millis).toBe(nowMock);
      expect(result.startMillis.millis).toBe(activationTime);

      vi.restoreAllMocks();
    });
  });

  describe('collectSystemInfo', () => {
    it('should gather all system info fields', async () => {
      // GIVEN
      const mockVersionProvider = {
        getExtensionVersion: vi.fn().mockResolvedValue('1.2.3')
      };
      const command = createTestCommand({ versionProvider: mockVersionProvider });

      // WHEN
      const result = await (command as any).collectSystemInfo();

      // THEN
      expect(result.thorgVersion).toBe('1.2.3');
      expect(result.vscodeVersion).toBeDefined();
      expect(result.osVersion).toBeDefined();
      expect(result.osVersion).toMatch(/\(.*\)/); // Should have arch in parens
    });
  });
});

// Test helper dependencies type
interface TestCommandDeps {
  collector?: {
    collect: ReturnType<typeof vi.fn>;
    collectInMemory: ReturnType<typeof vi.fn>;
  };
  combinedLogsDir?: {
    resolve: ReturnType<typeof vi.fn>;
    mkdirs: ReturnType<typeof vi.fn>;
  };
  userMessagesDir?: {
    resolve: ReturnType<typeof vi.fn>;
    mkdirs: ReturnType<typeof vi.fn>;
  };
  formatter?: {
    formatAsMarkdown: ReturnType<typeof vi.fn>;
  };
  quickPickFactory?: {
    create: ReturnType<typeof vi.fn>;
  };
  versionProvider?: {
    getExtensionVersion: ReturnType<typeof vi.fn>;
  };
}

// Test helper to create command with mocks
function createTestCommand(overrides: Partial<TestCommandDeps> = {}) {
  const mockCollector = overrides.collector || {
    collect: vi.fn(),
    collectInMemory: vi.fn()
  };

  const mockCombinedLogsDir = overrides.combinedLogsDir || {
    resolve: vi.fn(),
    mkdirs: vi.fn()
  };

  const mockUserMessagesDir = overrides.userMessagesDir || {
    resolve: vi.fn(),
    mkdirs: vi.fn()
  };

  const mockFormatter = overrides.formatter || {
    formatAsMarkdown: vi.fn()
  };

  const mockQuickPickFactory = overrides.quickPickFactory || {
    create: vi.fn()
  };

  const mockVersionProvider = overrides.versionProvider || {
    getExtensionVersion: vi.fn().mockResolvedValue('1.0.0')
  };

  return new CaptureLogsCommand(
    mockCollector as any,
    mockCombinedLogsDir as any,
    mockUserMessagesDir as any,
    mockFormatter as any,
    mockQuickPickFactory as any,
    mockVersionProvider as any,
    NoOpOutFactory.INSTANCE,
    Date.now() as any // thorgActivationStartMillis
  );
}
