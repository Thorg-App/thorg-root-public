/* eslint-disable node/no-sync */
import { describe, it, expect, beforeEach } from 'vitest';
import { LogEntry } from '@thorg/core-shared';
import { WinstonLoggerFactory } from './WinstonLoggerFactory';
import path from 'path';
import fs from 'fs/promises';
import fsSync from 'fs';

/**
 * Explanation of why LogEntry fields must not clash with Winston auto-added fields.
 */
const WHY_NO_CLASH =
  'LogEntry fields must not clash with Winston auto-added fields because when we log a LogEntry ' +
  'with Winston (e.g., logger.info(message, logEntry)), if field names overlap, Winston will overwrite ' +
  'LogEntry fields or vice versa, causing data loss or corruption in the logs. Each system needs ' +
  'its own names to preserve data integrity.';

/**
 * Fields that Winston auto-adds and that we expect to clash with LogEntry.
 * These are INTENTIONAL clashes that WinstonDailyRotatingFileSinkImpl handles by:
 * - Extracting `message` from LogEntry and passing it as first param to Winston
 * - Extracting `logLevel` from LogEntry and mapping it to Winston's `level`
 * - The LogEntry's `timestamp` remains in metadata (nested under the LogEntry object)
 *
 * This test verifies that ONLY these expected clashes exist, and no new ones are introduced.
 */
const EXPECTED_WINSTON_CLASHES = new Set(['message', 'timestamp']);

/**
 * Tests to ensure LogEntry field names do not clash with Winston's auto-added fields.
 */
describe('LogEntry_noClashWithWinston', () => {
  const testLogDir = path.join(process.cwd(), '.tmp', 'log-entry-winston-clash-test');

  beforeEach(async () => {
    // Clean up test directory before each test
    if (fsSync.existsSync(testLogDir)) {
      await fs.rm(testLogDir, { recursive: true });
    }
    await fs.mkdir(testLogDir, { recursive: true });
  });

  it('should ensure LogEntry fields do not clash with Winston auto-added fields', async () => {
    // STEP 1: Find out what keys Winston logs
    const logFilePath = path.join(testLogDir, 'winston-auto-fields');
    const { logger } = await WinstonLoggerFactory.createDailyRotatingFileLogger(logFilePath);

    // Log an empty object to see what Winston adds
    logger.info('test message', {});

    // Flush and close (Winston's close() is synchronous)
    logger.close();

    // Wait for file system
    await new Promise((resolve) => setTimeout(resolve, 300));

    // Read the log file
    const files = await fs.readdir(testLogDir);
    const logFile = files.find((f) => f.startsWith('winston-auto-fields'));
    if (!logFile) {
      throw new Error('Log file not created');
    }

    const logContent = await fs.readFile(path.join(testLogDir, logFile), 'utf-8');
    const winstonLoggedEntry = JSON.parse(logContent.trim());
    const winstonKeys = new Set(Object.keys(winstonLoggedEntry));

    // STEP 2: Find out what keys LogEntry has
    const sampleLogEntry: LogEntry = {
      sequenceNum: 0,
      origin: 'vsc_main' as any,
      timestamp: '',
      logLevel: 'INFO' as any,
      clazz: '',
      message: '',
      values: [],
    };
    const logEntryKeys = new Set(Object.keys(sampleLogEntry));

    // STEP 3: Find all clashes
    const clashes = new Set<string>();
    for (const logEntryKey of logEntryKeys) {
      if (winstonKeys.has(logEntryKey)) {
        clashes.add(logEntryKey);
      }
    }

    // STEP 4: Check that clashes match expected clashes exactly
    const unexpectedClashes = Array.from(clashes).filter((key) => !EXPECTED_WINSTON_CLASHES.has(key));
    const missingExpectedClashes = Array.from(EXPECTED_WINSTON_CLASHES).filter((key) => !clashes.has(key));

    // FAIL if there are unexpected clashes
    if (unexpectedClashes.length > 0) {
      const clashList = unexpectedClashes.map((field) => `  - "${field}"`).join('\n');

      throw new Error(
        `❌ UNEXPECTED FIELD NAME CLASH DETECTED ❌\n\n` +
          `Found ${unexpectedClashes.length} UNEXPECTED field name(s) that exist in BOTH LogEntry and Winston:\n\n` +
          `${clashList}\n\n` +
          `WHY THIS IS A PROBLEM:\n${WHY_NO_CLASH}\n\n` +
          `Expected clashes (handled in implementation): [${Array.from(EXPECTED_WINSTON_CLASHES).sort().join(', ')}]\n` +
          `Actual clashes: [${Array.from(clashes).sort().join(', ')}]\n\n` +
          `LogEntry keys: [${Array.from(logEntryKeys).sort().join(', ')}]\n\n` +
          `Winston keys: [${Array.from(winstonKeys).sort().join(', ')}]\n`
      );
    }

    // FAIL if expected clashes are missing (Winston changed its behavior)
    if (missingExpectedClashes.length > 0) {
      const missingList = missingExpectedClashes.map((field) => `  - "${field}"`).join('\n');

      throw new Error(
        `❌ EXPECTED FIELD CLASHES ARE MISSING ❌\n\n` +
          `Expected these fields to clash but they don't:\n\n` +
          `${missingList}\n\n` +
          `This means Winston's auto-added fields have changed!\n\n` +
          `Expected clashes: [${Array.from(EXPECTED_WINSTON_CLASHES).sort().join(', ')}]\n` +
          `Actual clashes: [${Array.from(clashes).sort().join(', ')}]\n\n` +
          `Winston keys: [${Array.from(winstonKeys).sort().join(', ')}]\n`
      );
    }

    // SUCCESS - clashes match expected clashes exactly
    expect(Array.from(clashes).sort()).toEqual(Array.from(EXPECTED_WINSTON_CLASHES).sort());
  });
});
