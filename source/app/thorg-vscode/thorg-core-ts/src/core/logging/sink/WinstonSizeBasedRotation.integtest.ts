/* eslint-disable node/no-sync */
import { describe, it, expect, beforeEach } from 'vitest';
import { WinstonLoggerFactory } from './WinstonLoggerFactory';
import path from 'path';
import fs from 'fs/promises';
import fsSync from 'fs';

describe('Winston Size-Based Rotation - Integration Test', () => {
  const testLogDir = path.join(process.cwd(), '.tmp', 'winston-size-rotation-integtest');

  beforeEach(async () => {
    // Clean up test directory before each test
    if (fsSync.existsSync(testLogDir)) {
      await fs.rm(testLogDir, { recursive: true });
    }
    await fs.mkdir(testLogDir, { recursive: true });
  });

  it('should preserve all log entries during size-based rotation without data loss', async () => {
    // GIVEN: A logger configured with small maxSize (1MB) to trigger rotation
    const logFilePath = path.join(testLogDir, 'rotation-test');
    const { logger, transport } = await WinstonLoggerFactory.createDailyRotatingFileLogger(
      logFilePath,
      {
        maxSize: '1m', // 1 MB - small enough to trigger rotation with our test data
        maxFiles: 10, // Keep up to 10 files
        level: 'silly',
      }
    );

    // WHEN: We write many log entries with sequential counters (~1KB each)
    const numEntries = 2000; // Should trigger rotation with 1KB entries
    const paddingSize = 950; // Padding to make each entry ~1KB (accounting for JSON overhead)
    const padding = 'x'.repeat(paddingSize);

    for (let counter = 0; counter < numEntries; counter++) {
      logger.info(`Log entry ${counter}`, {
        counter,
        padding,
        timestamp: new Date().toISOString(),
      });
    }

    // Close logger to ensure all writes are flushed
    logger.close();

    // Wait for file system to complete all writes
    await new Promise((resolve) => setTimeout(resolve, 1000));

    // THEN: Read all log files and verify no entries were lost
    const files = await fs.readdir(testLogDir);
    // Match: rotation-test.YYYY_MM_DD.log and rotation-test.YYYY_MM_DD.log.N
    const logFiles = files.filter((f) => f.startsWith('rotation-test') && f.includes('.log'));

    // Should have created multiple files due to rotation
    expect(logFiles.length).toBeGreaterThan(1);
    console.log(`Created ${logFiles.length} log files during rotation`);

    // Read all log entries from all files
    const allCounters: number[] = [];

    for (const logFile of logFiles) {
      const logContent = await fs.readFile(path.join(testLogDir, logFile), 'utf-8');
      const lines = logContent.trim().split('\n');

      for (const line of lines) {
        if (line.trim()) {
          try {
            const logEntry = JSON.parse(line);
            if (typeof logEntry.counter === 'number') {
              allCounters.push(logEntry.counter);
            }
          } catch (error) {
            console.error(`Failed to parse log line: ${line.substring(0, 100)}...`);
            throw error;
          }
        }
      }
    }

    // Verify we got all entries
    expect(allCounters.length).toBe(numEntries);

    // Sort counters to verify they're sequential
    allCounters.sort((a, b) => a - b);

    // Verify no gaps in the sequence (no lost entries)
    for (let i = 0; i < numEntries; i++) {
      expect(allCounters[i]).toBe(i);
    }

    console.log(`Successfully verified all ${numEntries} log entries were preserved during rotation`);
  });

  it('should handle rotation with different entry sizes', async () => {
    // GIVEN: A logger with 1MB max size
    const logFilePath = path.join(testLogDir, 'varied-size-test');
    const { logger, transport } = await WinstonLoggerFactory.createDailyRotatingFileLogger(
      logFilePath,
      {
        maxSize: '1m',
        maxFiles: 5,
        level: 'silly',
      }
    );

    // WHEN: We write entries of varying sizes
    const numEntries = 1500;
    const counters: number[] = [];

    for (let counter = 0; counter < numEntries; counter++) {
      // Vary entry size: some small, some large
      const paddingSize = counter % 2 === 0 ? 100 : 900;
      const padding = 'y'.repeat(paddingSize);

      logger.info(`Entry ${counter}`, {
        counter,
        padding,
        size: paddingSize,
      });

      counters.push(counter);
    }

    logger.close();
    await new Promise((resolve) => setTimeout(resolve, 1000));

    // THEN: All entries should be present
    const files = await fs.readdir(testLogDir);
    // Match: varied-size-test.YYYY_MM_DD.log and varied-size-test.YYYY_MM_DD.log.N
    const logFiles = files.filter((f) => f.startsWith('varied-size-test') && f.includes('.log'));

    const recoveredCounters: number[] = [];

    for (const logFile of logFiles) {
      const logContent = await fs.readFile(path.join(testLogDir, logFile), 'utf-8');
      const lines = logContent.trim().split('\n');

      for (const line of lines) {
        if (line.trim()) {
          const logEntry = JSON.parse(line);
          if (typeof logEntry.counter === 'number') {
            recoveredCounters.push(logEntry.counter);
          }
        }
      }
    }

    // Verify all entries recovered
    expect(recoveredCounters.length).toBe(numEntries);

    // Verify no duplicates (each counter appears exactly once)
    const uniqueCounters = new Set(recoveredCounters);
    expect(uniqueCounters.size).toBe(numEntries);

    // Verify all expected counters are present
    recoveredCounters.sort((a, b) => a - b);
    for (let i = 0; i < numEntries; i++) {
      expect(recoveredCounters[i]).toBe(i);
    }

    console.log(`Successfully verified ${numEntries} entries with varied sizes`);
  });

  it('should create files with incremented names when size limit is exceeded', async () => {
    // GIVEN: A logger with very small maxSize to force multiple rotations quickly
    const logFilePath = path.join(testLogDir, 'file-naming');
    const { logger, transport } = await WinstonLoggerFactory.createDailyRotatingFileLogger(
      logFilePath,
      {
        maxSize: '500k', // 500KB - even smaller to force more rotations
        maxFiles: 20,
        level: 'silly',
      }
    );

    // WHEN: We write enough entries to trigger multiple rotations
    const numEntries = 1000;
    const padding = 'z'.repeat(800);

    for (let counter = 0; counter < numEntries; counter++) {
      logger.info(`Entry ${counter}`, { counter, padding });
    }

    logger.close();
    await new Promise((resolve) => setTimeout(resolve, 1000));

    // THEN: Multiple log files should exist with date pattern
    const files = await fs.readdir(testLogDir);
    // Match: file-naming.YYYY_MM_DD.log and file-naming.YYYY_MM_DD.log.N
    const logFiles = files.filter((f) => f.startsWith('file-naming') && f.includes('.log'));

    expect(logFiles.length).toBeGreaterThan(1);

    // Verify filename format matches Winston's pattern (basename.YYYY_MM_DD.log[.N])
    // Use UTC time to match Winston's configuration (utc: true)
    const today = new Date();
    const year = today.getUTCFullYear();
    const month = String(today.getUTCMonth() + 1).padStart(2, '0');
    const day = String(today.getUTCDate()).padStart(2, '0');
    const datePattern = `${year}_${month}_${day}`;

    for (const logFile of logFiles) {
      // Should match pattern: file-naming.YYYY_MM_DD.log or file-naming.YYYY_MM_DD.log.N
      expect(logFile).toMatch(new RegExp(`file-naming\\.${datePattern}\\.log(\\.\\d+)?`));
    }

    console.log(`Created ${logFiles.length} files with proper naming pattern:`, logFiles);
  });
});
