import { beforeEach, describe, expect, it } from 'vitest';
import { LogFileBaseName, WinstonDailyRotatingFileSinkFactory } from '.';
import { Directory } from '../../file/directory/Directory';
import { ClientLogOrigin, ConsoleLogSink, LogEntry, LogEntryFactory, LogLevel } from '@thorg/core-shared';
import path from 'path';
import fs from 'fs/promises';

/**
 * [LogFlushDelayConfig](thorg://notes/nif4buiz1472kakvnzixony)
 *
 * Integration test to verify Winston logs are flushed to disk quickly
 * after logging, without requiring long delays.
 *
 * This test validates that the `highWaterMark: 0` configuration in
 * WinstonLoggerFactory ensures logs are written to the OS immediately,
 * making them available for reading with minimal delay.
 *
 * @AnchorPoint("anchor_point.oOKTftJ4BCLqgHGHTjUD5Eqh.E")
 */
describe('WinstonDailyRotatingFileSinkImpl - Flush Timing Integration Test', () => {
  const testLogDir = new Directory(path.join(process.cwd(), '.tmp', 'winston-flush-timing-integtest'));
  const backupSink = new ConsoleLogSink();

  beforeEach(async () => {
    // GIVEN: Clean test directory before each test
    await testLogDir.deleteIfExists();
    await testLogDir.mkdirs();
  });

  it('should flush log entry to disk within 50ms', async () => {
    // GIVEN: A WinstonDailyRotatingFileSink configured for a test directory
    const sink = await WinstonDailyRotatingFileSinkFactory.create(
      testLogDir,
      'flush-test' as LogFileBaseName,
      backupSink,
      new LogEntryFactory(ClientLogOrigin.TESTS)
    );

    const logEntry: LogEntry = {
      sequenceNum: 1,
      timestamp: new Date().toISOString(),
      logLevel: LogLevel.INFO,
      clazz: 'FlushTimingTest',
      message: 'Test log entry for flush timing verification',
      values: [],
      origin: ClientLogOrigin.MAIN_VSC,
    };

    // WHEN: We write a log entry
    await sink.logImpl(logEntry);

    // Wait only 50ms (much shorter than previous delays)
    // With highWaterMark: 0, logs should be written to OS immediately
    await new Promise((resolve) => setTimeout(resolve, 50));

    // THEN: The log file should exist and contain the entry
    const files = await fs.readdir(testLogDir.path.path);
    expect(files.length).toBeGreaterThan(0);

    // Find the log file with today's date (in UTC, matching Winston config)
    const today = new Date();
    const year = today.getUTCFullYear();
    const month = String(today.getUTCMonth() + 1).padStart(2, '0');
    const day = String(today.getUTCDate()).padStart(2, '0');
    const expectedFileName = `flush-test.${year}_${month}_${day}.log`;

    expect(files).toContain(expectedFileName);

    // Verify the log file contains the message
    const logFilePath = path.join(testLogDir.path.path, expectedFileName);
    const logContent = await fs.readFile(logFilePath, 'utf-8');
    expect(logContent).toContain('Test log entry for flush timing verification');
    expect(logContent).toContain('FlushTimingTest');

    // Clean up
    await sink.dispose();
  });

  it('should flush multiple log entries quickly without buffering delays', async () => {
    // GIVEN: A WinstonDailyRotatingFileSink
    const sink = await WinstonDailyRotatingFileSinkFactory.create(
      testLogDir,
      'multi-flush-test' as LogFileBaseName,
      backupSink,
      new LogEntryFactory(ClientLogOrigin.TESTS)
    );

    // WHEN: We write multiple log entries
    const numEntries = 10;
    for (let i = 0; i < numEntries; i++) {
      const logEntry: LogEntry = {
        sequenceNum: i,
        timestamp: new Date().toISOString(),
        logLevel: LogLevel.INFO,
        clazz: 'MultiFlushTest',
        message: `Log entry ${i}`,
        values: [],
        origin: ClientLogOrigin.MAIN_VSC,
      };
      await sink.logImpl(logEntry);
    }

    // Wait only 50ms total (not per entry)
    await new Promise((resolve) => setTimeout(resolve, 50));

    // THEN: All log entries should be present in the file
    const files = await fs.readdir(testLogDir.path.path);
    const logFile = files.find((f) => f.startsWith('multi-flush-test') && f.endsWith('.log'));
    expect(logFile).toBeDefined();

    const logFilePath = path.join(testLogDir.path.path, logFile!);
    const logContent = await fs.readFile(logFilePath, 'utf-8');
    const logLines = logContent.trim().split('\n').filter((line) => line.length > 0);

    // Verify all entries are present
    expect(logLines.length).toBe(numEntries);
    for (let i = 0; i < numEntries; i++) {
      expect(logContent).toContain(`Log entry ${i}`);
    }

    // Clean up
    await sink.dispose();
  });
});
