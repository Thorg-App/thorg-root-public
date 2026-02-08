import { describe, it, expect } from 'vitest';

describe('Combined Logs Public API Exports', () => {
  it('THEN should export all main classes from combinedLogs module', async () => {
    // WHEN
    const exports = await import('./index');

    // THEN
    expect(exports.CombinedLogsCollectorImpl).toBeDefined();
    expect(exports.CombinedLogsCollectorFactory).toBeDefined();
    expect(exports.LogFileFinder).toBeDefined();
    expect(exports.LogFileProcessor).toBeDefined();
  });

  it('THEN should export all data types from combinedLogs module', async () => {
    // WHEN
    const exports = await import('./index');

    // THEN - Data types
    expect(exports.CombinedLogsError).toBeDefined();
    expect(exports.EpochMillis).toBeDefined();
    expect(exports.isValidDateRange).toBeDefined();
    expect(exports.ProcessingErrorType).toBeDefined();
  });

  it('THEN should export from main logging module', async () => {
    // WHEN
    const exports = await import('../index');

    // THEN - Should include combinedLogs exports
    expect(exports.CombinedLogsCollectorFactory).toBeDefined();
    expect(exports.CombinedLogsCollectorImpl).toBeDefined();
  });
});
