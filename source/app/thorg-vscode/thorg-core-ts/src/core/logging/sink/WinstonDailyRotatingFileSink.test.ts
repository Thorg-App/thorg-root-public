import { beforeEach, describe, expect, it } from 'vitest';
import { LogFileBaseName, WinstonDailyRotatingFileSinkFactory } from '.';
import { Directory } from '../../file/directory/Directory';
import { ClientLogOrigin, ConsoleLogSink, LogEntry, LogEntryFactory, LogLevel } from '@thorg/core-shared';
import path from 'path';
import fs from 'fs/promises';
import { PlatformDetector } from '../../util/platform/PlatformDetector';

describe('WinstonDailyRotatingFileSink', () => {
  const testLogDir = new Directory(path.join(process.cwd(), '.tmp', 'winston-rotating-sink-test'));
  const backupSink = new ConsoleLogSink();

  beforeEach(async () => {
    // Clean up test directory before each test
    await testLogDir.deleteIfExists();
    await testLogDir.mkdirs();
  });

  it('should write log entries to daily rotating files', async () => {
    // GIVEN: A WinstonDailyRotatingFileSink configured for a test directory
    const sink = await WinstonDailyRotatingFileSinkFactory.create(
      testLogDir,
      'test-app' as LogFileBaseName,
      backupSink,
      new LogEntryFactory(ClientLogOrigin.TESTS)
    );

    const logEntry: LogEntry = {
      sequenceNum: 1,
      timestamp: new Date().toISOString(),
      logLevel: LogLevel.INFO,
      clazz: 'TestClass',
      message: 'Test log message',
      values: [],
      origin: ClientLogOrigin.MAIN_VSC,
    };

    // WHEN: We write a log entry
    await sink.logImpl(logEntry);

    // Properly dispose to flush logs
    await sink.dispose();

    // Wait for file system
    await new Promise((resolve) => setTimeout(resolve, 300));

    // THEN: A log file should be created with today's date (in UTC, matching Winston config)
    const files = await fs.readdir(testLogDir.path.path);
    expect(files.length).toBeGreaterThan(0);

    const today = new Date();
    const year = today.getUTCFullYear();
    const month = String(today.getUTCMonth() + 1).padStart(2, '0');
    const day = String(today.getUTCDate()).padStart(2, '0');
    const expectedFileName = `test-app.${year}_${month}_${day}.log`;

    expect(files).toContain(expectedFileName);

    // Verify the log file contains the message
    const logFilePath = path.join(testLogDir.path.path, expectedFileName);
    const logContent = await fs.readFile(logFilePath, 'utf-8');
    expect(logContent).toContain('Test log message');
    expect(logContent).toContain('TestClass');
  });

  it('should handle all log levels correctly', async () => {
    // GIVEN: A WinstonDailyRotatingFileSink
    const sink = await WinstonDailyRotatingFileSinkFactory.create(
      testLogDir,
      'log-levels' as LogFileBaseName,
      backupSink,
      new LogEntryFactory(ClientLogOrigin.TESTS)
    );

    const logLevels = [
      LogLevel.ERROR,
      LogLevel.WARN,
      LogLevel.DATA_ERROR,
      LogLevel.INFO,
      LogLevel.DEBUG,
      LogLevel.TRACE,
    ];

    // WHEN: We log entries with different levels
    for (let i = 0; i < logLevels.length; i++) {
      const logEntry: LogEntry = {
        sequenceNum: i,
        timestamp: new Date().toISOString(),
        logLevel: logLevels[i],
        clazz: 'LogLevelTest',
        message: `${logLevels[i]} level message`,
        values: [],
        origin: ClientLogOrigin.MAIN_VSC,
      };

      await sink.logImpl(logEntry);
    }

    // Properly dispose to flush logs
    await sink.dispose();

    // Wait for file system
    await new Promise((resolve) => setTimeout(resolve, 300));

    // THEN: All log entries should be written
    const files = await fs.readdir(testLogDir.path.path);
    expect(files.length).toBeGreaterThan(0);

    // Filter out Winston audit files
    const logFile = files.find((f) => f.startsWith('log-levels') && f.endsWith('.log'));
    expect(logFile).toBeDefined();

    const logFilePath = path.join(testLogDir.path.path, logFile!);
    const logContent = await fs.readFile(logFilePath, 'utf-8');

    // Verify all log levels are present
    for (const level of logLevels) {
      expect(logContent).toContain(`${level} level message`);
    }
  });

  it('should include structured data in log entries', async () => {
    // GIVEN: A WinstonDailyRotatingFileSink
    const sink = await WinstonDailyRotatingFileSinkFactory.create(
      testLogDir,
      'structured' as LogFileBaseName,
      backupSink,
      new LogEntryFactory(ClientLogOrigin.TESTS)
    );

    const logEntry: LogEntry = {
      sequenceNum: 42,
      timestamp: '2025-10-11T10:30:00.000Z',
      logLevel: LogLevel.INFO,
      clazz: 'StructuredDataTest',
      message: 'Structured log message',
      values: [
        {
          value: 'test-value',
          type: 'STRING',
          user_specificity: 'USER_NON_IDENTIFYING',
        },
      ],
      origin: ClientLogOrigin.WEBVIEW_MAIN,
    };

    // WHEN: We write the log entry
    await sink.logImpl(logEntry);
    await sink.dispose();

    // Wait for file system
    await new Promise((resolve) => setTimeout(resolve, 300));

    // THEN: The log file should contain all structured data
    const files = await fs.readdir(testLogDir.path.path);
    // Filter out Winston audit files
    const logFile = files.find((f) => f.startsWith('structured') && f.endsWith('.log'));
    expect(logFile).toBeDefined();

    const logFilePath = path.join(testLogDir.path.path, logFile!);
    const logContent = await fs.readFile(logFilePath, 'utf-8');

    // Parse the JSON log entry
    const logLines = logContent.trim().split('\n');
    const parsedLog = JSON.parse(logLines[0]);

    expect(parsedLog.sequenceNum).toBe(42);
    // Winston auto-adds its own timestamp field, so we just verify it exists
    // (it will be different from the LogEntry's timestamp field in the metadata)
    expect(parsedLog.timestamp).toBeDefined();
    expect(parsedLog.clazz).toBe('StructuredDataTest');
    expect(parsedLog.origin).toBe('vsc_webview_main');
    expect(parsedLog.message).toBe('Structured log message');
  });

  it('should handle DATA_ERROR log level with special flag', async () => {
    // GIVEN: A WinstonDailyRotatingFileSink
    const sink = await WinstonDailyRotatingFileSinkFactory.create(
      testLogDir,
      'data-error' as LogFileBaseName,
      backupSink,
      new LogEntryFactory(ClientLogOrigin.TESTS)
    );

    const logEntry: LogEntry = {
      sequenceNum: 1,
      timestamp: new Date().toISOString(),
      logLevel: LogLevel.DATA_ERROR,
      clazz: 'DataErrorTest',
      message: 'Data validation failed',
      values: [],
      origin: ClientLogOrigin.MAIN_VSC,
    };

    // WHEN: We write a DATA_ERROR log entry
    await sink.logImpl(logEntry);
    await sink.dispose();

    // Wait for file system
    await new Promise((resolve) => setTimeout(resolve, 300));

    // THEN: The log should contain the isDataError flag
    const files = await fs.readdir(testLogDir.path.path);
    const logFile = files.find((f) => f.startsWith('data-error'));
    expect(logFile).toBeDefined();
    const logFilePath = path.join(testLogDir.path.path, logFile!);
    const logContent = await fs.readFile(logFilePath, 'utf-8');

    // Parse the first log line (Winston writes one JSON object per line)
    const logLines = logContent.trim().split('\n');
    const parsedLog = JSON.parse(logLines[0]);
    expect(parsedLog.log_level).toBe("DATA_ERROR");
    expect(parsedLog.message).toBe('Data validation failed');
  });

  it('should create log directory if it does not exist', async () => {
    // GIVEN: A directory that doesn't exist yet
    const nonExistentDir = testLogDir.resolveDirectory('new-subdir');
    expect(await nonExistentDir.exists()).toBe(false);

    // WHEN: We create a sink pointing to that directory
    const sink = await WinstonDailyRotatingFileSinkFactory.create(
      nonExistentDir,
      'auto-create' as LogFileBaseName,
      backupSink,
      new LogEntryFactory(ClientLogOrigin.TESTS)
    );

    const logEntry: LogEntry = {
      sequenceNum: 1,
      timestamp: new Date().toISOString(),
      logLevel: LogLevel.INFO,
      clazz: 'AutoCreateTest',
      message: 'Directory should be auto-created',
      values: [],
      origin: ClientLogOrigin.MAIN_VSC,
    };

    await sink.logImpl(logEntry);
    await sink.dispose();

    // Wait for file system
    await new Promise((resolve) => setTimeout(resolve, 300));

    // THEN: The directory should be created and contain log files
    expect(await nonExistentDir.exists()).toBe(true);
    const files = await fs.readdir(nonExistentDir.path.path);
    expect(files.length).toBeGreaterThan(0);
  });

  it('should handle ALL LogLevel enum values - exhaustiveness test', async () => {
    // GIVEN: A WinstonDailyRotatingFileSink
    const sink = await WinstonDailyRotatingFileSinkFactory.create(
      testLogDir,
      'exhaustive' as LogFileBaseName,
      backupSink,
      new LogEntryFactory(ClientLogOrigin.TESTS)
    );

    // WHEN: We get all LogLevel enum values
    const allLogLevels: LogLevel[] = Object.values(LogLevel);

    // Create a log entry for each level
    const logPromises = allLogLevels.map(async (level, index) => {
      const logEntry: LogEntry = {
        sequenceNum: index,
        timestamp: new Date().toISOString(),
        logLevel: level,
        clazz: 'ExhaustivenessTest',
        message: `Testing ${level}`,
        values: [],
        origin: ClientLogOrigin.MAIN_VSC,
      };
      await sink.logImpl(logEntry);
    });

    await Promise.all(logPromises);
    await sink.dispose();

    // Wait for file system
    await new Promise((resolve) => setTimeout(resolve, 300));

    // THEN: All log levels should be written successfully
    const files = await fs.readdir(testLogDir.path.path);
    expect(files.length).toBeGreaterThan(0);

    const logFile = files.find((f) => f.startsWith('exhaustive'));
    expect(logFile).toBeDefined();

    const logFilePath = path.join(testLogDir.path.path, logFile!);
    const logContent = await fs.readFile(logFilePath, 'utf-8');

    // Verify all log levels were written
    for (const level of allLogLevels) {
      expect(logContent).toContain(`Testing ${level}`);
    }

    // This test ensures that if a new LogLevel is added to the enum,
    // the implementation must handle it or TypeScript will fail compilation
    // due to the exhaustiveness check in the switch statement
  });

  it('should verify switch statement handles exactly the expected LogLevel values', async () => {
    // GIVEN: The set of LogLevel enum values we expect
    const expectedLogLevels = new Set<LogLevel>([
      LogLevel.ERROR,
      LogLevel.WARN,
      LogLevel.DATA_ERROR,
      LogLevel.INFO_HIGHLIGHT,
      LogLevel.INFO,
      LogLevel.DEBUG,
      LogLevel.TRACE,
    ]);

    // WHEN: We get all LogLevel enum values from the actual enum
    const actualLogLevels = new Set<LogLevel>(Object.values(LogLevel));

    // THEN: They should match exactly
    expect(actualLogLevels.size).toBe(expectedLogLevels.size);
    for (const level of expectedLogLevels) {
      expect(actualLogLevels.has(level)).toBe(true);
    }

    // This test will fail if:
    // 1. A new LogLevel is added to the enum (actualLogLevels.size will be larger)
    // 2. A LogLevel is removed (actualLogLevels.size will be smaller or the has check will fail)
    // This forces developers to update this test AND the switch statement together
  });

  it('should dispose properly and flush logs', async () => {
    // GIVEN: A WinstonDailyRotatingFileSink with pending logs
    const sink = await WinstonDailyRotatingFileSinkFactory.create(
      testLogDir,
      'dispose-test' as LogFileBaseName,
      backupSink,
      new LogEntryFactory(ClientLogOrigin.TESTS)
    );

    const logEntry: LogEntry = {
      sequenceNum: 1,
      timestamp: new Date().toISOString(),
      logLevel: LogLevel.INFO,
      clazz: 'DisposeTest',
      message: 'Log before dispose',
      values: [],
      origin: ClientLogOrigin.MAIN_VSC,
    };

    await sink.logImpl(logEntry);

    // WHEN: We dispose the sink
    await sink.dispose();

    // Wait for file system
    await new Promise((resolve) => setTimeout(resolve, 300));

    // THEN: The log should be flushed and written
    const files = await fs.readdir(testLogDir.path.path);
    const logFile = files.find((f) => f.startsWith('dispose-test'));
    expect(logFile).toBeDefined();

    const logFilePath = path.join(testLogDir.path.path, logFile!);
    const logContent = await fs.readFile(logFilePath, 'utf-8');
    expect(logContent).toContain('Log before dispose');
  });

  it('should handle rapid sequential logging without data loss', async () => {
    // GIVEN: A WinstonDailyRotatingFileSink
    const sink = await WinstonDailyRotatingFileSinkFactory.create(
      testLogDir,
      'rapid-log' as LogFileBaseName,
      backupSink,
      new LogEntryFactory(ClientLogOrigin.TESTS)
    );

    const logCount = 100;
    const logPromises: Promise<void>[] = [];

    // WHEN: We log many entries rapidly
    for (let i = 0; i < logCount; i++) {
      const logEntry: LogEntry = {
        sequenceNum: i,
        timestamp: new Date().toISOString(),
        logLevel: LogLevel.INFO,
        clazz: 'RapidLogTest',
        message: `Rapid log ${i}`,
        values: [],
        origin: ClientLogOrigin.MAIN_VSC,
      };
      logPromises.push(sink.logImpl(logEntry));
    }

    await Promise.all(logPromises);
    await sink.dispose();

    // Wait for file system
    await new Promise((resolve) => setTimeout(resolve, 300));

    // THEN: All logs should be written
    const files = await fs.readdir(testLogDir.path.path);
    const logFile = files.find((f) => f.startsWith('rapid-log'));
    expect(logFile).toBeDefined();

    const logFilePath = path.join(testLogDir.path.path, logFile!);
    const logContent = await fs.readFile(logFilePath, 'utf-8');
    const logLines = logContent
      .trim()
      .split('\n')
      .filter((line) => line.length > 0);

    // Verify we have the expected number of log lines
    expect(logLines.length).toBe(logCount);

    // Verify a sample of messages
    expect(logContent).toContain('Rapid log 0');
    expect(logContent).toContain('Rapid log 50');
    expect(logContent).toContain('Rapid log 99');
  });

  it('should gracefully handle logging after disposal without throwing', async () => {
    // GIVEN: A disposed WinstonDailyRotatingFileSink
    const sink = await WinstonDailyRotatingFileSinkFactory.create(
      testLogDir,
      'disposed' as LogFileBaseName,
      backupSink,
      new LogEntryFactory(ClientLogOrigin.TESTS)
    );
    await sink.dispose();

    const logEntry: LogEntry = {
      sequenceNum: 1,
      timestamp: new Date().toISOString(),
      logLevel: LogLevel.INFO,
      clazz: 'DisposalTest',
      message: 'Log after disposal',
      values: [],
      origin: ClientLogOrigin.MAIN_VSC,
    };

    // WHEN: We attempt to log after disposal
    // THEN: It should not throw, but gracefully fall back to backup sink
    await expect(sink.logImpl(logEntry)).resolves.toBeUndefined();
  });

  it('should reject logFileBaseName containing the platform path separator', async () => {
    // GIVEN: A logFileBaseName containing the current platform's path separator
    const pathSeparator = PlatformDetector.FILE_SEPARATOR;
    const invalidBaseName = `invalid${pathSeparator}name` as LogFileBaseName;

    // WHEN/THEN: Creating the sink should throw an error
    await expect(
      WinstonDailyRotatingFileSinkFactory.create(
        testLogDir,
        invalidBaseName,
        backupSink,
        new LogEntryFactory(ClientLogOrigin.TESTS)
      )
    ).rejects.toThrow(`logFileBaseName cannot contain path separator [${pathSeparator}]`);
  });
});
