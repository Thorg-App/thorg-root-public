import { describe, it, expect, beforeEach } from 'vitest';
import { CaptureLogsReportFormatterVSC, SystemInfo } from './CaptureLogsReportFormatter';
import { NoOpOutFactory } from '@thorg/core-shared';
import { AbsoluteFilePath, EpochMillis, DateRangeUTC, TestPaths } from '@thorg/core';

describe('CaptureLogsReportFormatterVSC', () => {
  let formatter: CaptureLogsReportFormatterVSC;

  beforeEach(() => {
    formatter = new CaptureLogsReportFormatterVSC(NoOpOutFactory.INSTANCE);
  });

  describe('formatAsMarkdown', () => {
    it('should include all required sections', () => {
      // GIVEN
      const logsPath = TestPaths.join(TestPaths.thorgDir(), 'logs', 'test.log');
      const capturedLogsFile = new AbsoluteFilePath(logsPath);
      const totalCount = 142;
      const systemInfo = createMockSystemInfo();
      const dateRange = createMockDateRange(30); // 30 minutes

      // WHEN
      const result = formatter.formatAsMarkdown(
        capturedLogsFile,
        totalCount,
        systemInfo,
        dateRange
      );

      // THEN
      expect(result).toContain('# Thorg Logs Captured Successfully');
      expect(result).toContain('## Captured Logs File');
      expect(result).toContain('## Time Range');
      expect(result).toContain('## Log Statistics');
      expect(result).toContain('## System Information');
      expect(result).toContain('## Next Steps');
    });

    it('should display captured logs file path prominently', () => {
      // GIVEN
      const logFilePath = TestPaths.logFile('captured.log');
      const capturedLogsFile = new AbsoluteFilePath(logFilePath);
      const totalCount = 5;
      const systemInfo = createMockSystemInfo();
      const dateRange = createMockDateRange(5);

      // WHEN
      const result = formatter.formatAsMarkdown(
        capturedLogsFile,
        totalCount,
        systemInfo,
        dateRange
      );

      // THEN
      expect(result).toContain(`**Location**: \`${logFilePath}\``);
    });

    it('should show total count correctly', () => {
      // GIVEN
      const totalCount = 7;

      // WHEN
      const result = formatter.formatAsMarkdown(
        new AbsoluteFilePath(TestPaths.logFile('test.log')),
        totalCount,
        createMockSystemInfo(),
        createMockDateRange(10)
      );

      // THEN
      expect(result).toContain('**Total Log Entries**: 7');
    });

    it('should format time range correctly for minutes', () => {
      // GIVEN
      const dateRange = createMockDateRange(15); // 15 minutes

      // WHEN
      const result = formatter.formatAsMarkdown(
        new AbsoluteFilePath(TestPaths.logFile('test.log')),
        0,
        createMockSystemInfo(),
        dateRange
      );

      // THEN - exact durations (like 15 * 60 * 1000 ms) don't need "approximately"
      expect(result).toContain('**Duration**: 15 minutes');
    });

    it('should format time range correctly for 1 minute (singular)', () => {
      // GIVEN
      const dateRange = createMockDateRange(1); // 1 minute

      // WHEN
      const result = formatter.formatAsMarkdown(
        new AbsoluteFilePath(TestPaths.logFile('test.log')),
        0,
        createMockSystemInfo(),
        dateRange
      );

      // THEN - exact durations don't need "approximately"
      expect(result).toContain('**Duration**: 1 minute');
    });

    it('should format time range correctly for hours', () => {
      // GIVEN
      const dateRange = createMockDateRange(120); // 2 hours

      // WHEN
      const result = formatter.formatAsMarkdown(
        new AbsoluteFilePath(TestPaths.logFile('test.log')),
        0,
        createMockSystemInfo(),
        dateRange
      );

      // THEN - exact durations don't need "approximately"
      expect(result).toContain('**Duration**: 2 hours 0 minutes');
    });

    it('should format time range correctly for 1 hour (singular)', () => {
      // GIVEN
      const dateRange = createMockDateRange(60); // 1 hour

      // WHEN
      const result = formatter.formatAsMarkdown(
        new AbsoluteFilePath(TestPaths.logFile('test.log')),
        0,
        createMockSystemInfo(),
        dateRange
      );

      // THEN - exact durations don't need "approximately"
      expect(result).toContain('**Duration**: 1 hour 0 minutes');
    });

    it('should format time range correctly for hours and minutes', () => {
      // GIVEN
      const dateRange = createMockDateRange(90); // 1 hour 30 minutes

      // WHEN
      const result = formatter.formatAsMarkdown(
        new AbsoluteFilePath(TestPaths.logFile('test.log')),
        0,
        createMockSystemInfo(),
        dateRange
      );

      // THEN - exact durations don't need "approximately"
      expect(result).toContain('**Duration**: 1 hour 30 minutes');
    });

    it('should include system information', () => {
      // GIVEN
      const systemInfo: SystemInfo = {
        thorgVersion: '1.2.3',
        vscodeVersion: '1.85.0',
        osVersion: 'linux 6.12.10 (x64)'
      };

      // WHEN
      const result = formatter.formatAsMarkdown(
        new AbsoluteFilePath(TestPaths.logFile('test.log')),
        0,
        systemInfo,
        createMockDateRange(5)
      );

      // THEN
      expect(result).toContain('**Thorg Version**: 1.2.3');
      expect(result).toContain('**VSCode Version**: 1.85.0');
      expect(result).toContain('**OS**: linux 6.12.10 (x64)');
    });

    it('should include submit logs documentation link', () => {
      // WHEN
      const result = formatter.formatAsMarkdown(
        new AbsoluteFilePath(TestPaths.logFile('test.log')),
        0,
        createMockSystemInfo(),
        createMockDateRange(5)
      );

      // THEN
      expect(result).toContain('[How to Submit Logs](https://notes.thorg.app/notes/2sn38ayspyg7wa9xgc58k0i/)');
    });

    it('should handle zero logs', () => {
      // GIVEN
      const totalCount = 0;

      // WHEN
      const result = formatter.formatAsMarkdown(
        new AbsoluteFilePath(TestPaths.logFile('test.log')),
        totalCount,
        createMockSystemInfo(),
        createMockDateRange(5)
      );

      // THEN
      expect(result).toContain('**Total Log Entries**: 0');
    });

    it('should include both local and UTC timestamps', () => {
      // GIVEN
      const dateRange = createMockDateRange(15);

      // WHEN
      const result = formatter.formatAsMarkdown(
        new AbsoluteFilePath(TestPaths.logFile('test.log')),
        0,
        createMockSystemInfo(),
        dateRange
      );

      // THEN
      // Should show both Local and UTC labels
      expect(result).toContain('(Local)');
      expect(result).toContain('(UTC)');
      // Should have both start times
      expect(result).toMatch(/\*\*Start\*\*:.*\(Local\).*\/.*\(UTC\)/);
      // Should have both end times
      expect(result).toMatch(/\*\*End\*\*:.*\(Local\).*\/.*\(UTC\)/);
    });
  });
});

// Helper functions
function createMockSystemInfo(): SystemInfo {
  return {
    thorgVersion: '1.0.0',
    vscodeVersion: '1.85.0',
    osVersion: 'linux 6.12.10 (x64)'
  };
}

function createMockDateRange(minutes: number): DateRangeUTC {
  const endMillis = EpochMillis.fromMillis(1700000000000);
  const startMillis = EpochMillis.fromMillis(
    endMillis.millis - minutes * 60 * 1000
  );
  return { startMillis, endMillis };
}
