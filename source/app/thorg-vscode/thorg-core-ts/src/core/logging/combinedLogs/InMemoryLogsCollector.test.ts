import { describe, it, expect, beforeEach } from 'vitest';
import { InMemoryLogsCollector } from './InMemoryLogsCollector';
import { LogFileFinder } from './LogFileFinder';
import { LogLineParser } from './readin/LogLineParser';
import { DateRangeUTC } from './data/DateRangeUTC';
import { EpochMillis } from './data/EpochMillis';
import { AbsoluteFilePath } from '../../file/path/AbsoluteFilePath';
import { NoOpOutFactory } from '@thorg/core-shared';
import { ProcessingErrorType } from './data/ProcessingResult';
import { ReadInLogLine } from './readin/data/ReadInLogLine';
import { TestPaths } from '../../../testUtil/path';

// Mock implementations
class MockLogFileFinder extends LogFileFinder {
  private mockFiles: AbsoluteFilePath[] = [];

  setMockFiles(files: AbsoluteFilePath[]): void {
    this.mockFiles = files;
  }

  override async findLogFiles(_dateRange: DateRangeUTC): Promise<ReadonlyArray<AbsoluteFilePath>> {
    return this.mockFiles;
  }
}

describe('InMemoryLogsCollector', () => {
  let collector: InMemoryLogsCollector;
  let mockLogFileFinder: MockLogFileFinder;
  let logLineParser: LogLineParser;

  beforeEach(() => {
    const outFactory = NoOpOutFactory.INSTANCE;
    mockLogFileFinder = new MockLogFileFinder([], outFactory);
    logLineParser = new LogLineParser(outFactory);
    collector = new InMemoryLogsCollector(
      mockLogFileFinder,
      logLineParser,
      outFactory
    );
  });

  describe('collectInMemory', () => {
    it('GIVEN no log files found THEN should return empty result', async () => {
      // GIVEN
      mockLogFileFinder.setMockFiles([]);
      const dateRange = createDateRange(
        '2025-11-19T00:00:00.000Z',
        '2025-11-19T23:59:59.999Z'
      );

      // WHEN
      const result = await collector.collectInMemory(dateRange, () => true);

      // THEN
      expect(result.lines).toHaveLength(0);
      expect(result.errors).toHaveLength(0);
    });

    it('GIVEN log files with valid entries in range THEN should collect and sort by timestamp', async () => {
      // GIVEN
      const tempDir = await createTempDir();
      const logFile1 = await createTempLogFile(
        tempDir,
        'test1.2025_11_19.log',
        [
          createLogLineJson('2025-11-19T12:00:00.000Z', 'Message 1', 100),
          createLogLineJson('2025-11-19T12:02:00.000Z', 'Message 3', 102),
        ]
      );
      const logFile2 = await createTempLogFile(
        tempDir,
        'test2.2025_11_19.log',
        [createLogLineJson('2025-11-19T12:01:00.000Z', 'Message 2', 101)]
      );

      mockLogFileFinder.setMockFiles([logFile1, logFile2]);

      const dateRange = createDateRange(
        '2025-11-19T00:00:00.000Z',
        '2025-11-19T23:59:59.999Z'
      );

      // WHEN
      const result = await collector.collectInMemory(dateRange, () => true);

      // THEN
      expect(result.lines).toHaveLength(3);
      expect(result.errors).toHaveLength(0);

      // Verify sorted by timestamp
      expect(result.lines[0].message).toBe('Message 1');
      expect(result.lines[1].message).toBe('Message 2');
      expect(result.lines[2].message).toBe('Message 3');

      // Verify ascending sequence
      expect(result.lines[0].sequenceNum).toBe(100);
      expect(result.lines[1].sequenceNum).toBe(101);
      expect(result.lines[2].sequenceNum).toBe(102);

      // Cleanup
      await cleanupTempDir(tempDir);
    });

    it('GIVEN entries outside date range THEN should filter them out', async () => {
      // GIVEN
      const tempDir = await createTempDir();
      const logFile = await createTempLogFile(tempDir, 'test.2025_11_19.log', [
        createLogLineJson('2025-11-19T11:59:59.999Z', 'Before range', 1), // Before
        createLogLineJson('2025-11-19T12:00:00.000Z', 'In range', 2), // Start (inclusive)
        createLogLineJson('2025-11-19T13:00:00.000Z', 'In range 2', 3), // Middle
        createLogLineJson('2025-11-19T13:59:59.999Z', 'In range 3', 4), // End (inclusive)
        createLogLineJson('2025-11-19T14:00:00.000Z', 'After range', 5), // After
      ]);

      mockLogFileFinder.setMockFiles([logFile]);

      const dateRange = createDateRange(
        '2025-11-19T12:00:00.000Z',
        '2025-11-19T13:59:59.999Z'
      );

      // WHEN
      const result = await collector.collectInMemory(dateRange, () => true);

      // THEN
      expect(result.lines).toHaveLength(3);
      expect(result.lines[0].message).toBe('In range');
      expect(result.lines[1].message).toBe('In range 2');
      expect(result.lines[2].message).toBe('In range 3');
      expect(result.errors).toHaveLength(0);

      // Cleanup
      await cleanupTempDir(tempDir);
    });

    it('GIVEN invalid JSON lines THEN should collect errors and continue', async () => {
      // GIVEN
      const tempDir = await createTempDir();
      const logFile = await createTempLogFile(tempDir, 'test.2025_11_19.log', [
        createLogLineJson('2025-11-19T12:00:00.000Z', 'Valid 1', 1),
        'INVALID JSON {{{',
        createLogLineJson('2025-11-19T12:01:00.000Z', 'Valid 2', 2),
      ]);

      mockLogFileFinder.setMockFiles([logFile]);

      const dateRange = createDateRange(
        '2025-11-19T00:00:00.000Z',
        '2025-11-19T23:59:59.999Z'
      );

      // WHEN
      const result = await collector.collectInMemory(dateRange, () => true);

      // THEN
      expect(result.lines).toHaveLength(2);
      expect(result.lines[0].message).toBe('Valid 1');
      expect(result.lines[1].message).toBe('Valid 2');

      expect(result.errors).toHaveLength(1);
      expect(result.errors[0].errorType).toBe(
        ProcessingErrorType.JSON_PARSE_ERROR
      );
      expect(result.errors[0].lineNumber).toBe(2);

      // Cleanup
      await cleanupTempDir(tempDir);
    });

    it('GIVEN missing required fields THEN should collect errors and continue', async () => {
      // GIVEN
      const tempDir = await createTempDir();
      const logFile = await createTempLogFile(tempDir, 'test.2025_11_19.log', [
        createLogLineJson('2025-11-19T12:00:00.000Z', 'Valid', 1),
        JSON.stringify({ clazz: 'Test', level: 'info' }), // Missing required fields
        createLogLineJson('2025-11-19T12:01:00.000Z', 'Valid 2', 2),
      ]);

      mockLogFileFinder.setMockFiles([logFile]);

      const dateRange = createDateRange(
        '2025-11-19T00:00:00.000Z',
        '2025-11-19T23:59:59.999Z'
      );

      // WHEN
      const result = await collector.collectInMemory(dateRange, () => true);

      // THEN
      expect(result.lines).toHaveLength(2);
      expect(result.errors).toHaveLength(1);
      expect(result.errors[0].errorType).toBe(
        ProcessingErrorType.MISSING_TIMESTAMP
      );
      expect(result.errors[0].lineNumber).toBe(2);

      // Cleanup
      await cleanupTempDir(tempDir);
    });

    it('GIVEN invalid timestamp format THEN should collect errors and continue', async () => {
      // GIVEN
      const tempDir = await createTempDir();
      const invalidEntry = {
        clazz: 'Test',
        level: 'info',
        message: 'Test',
        origin: 'vsc_main',
        sequenceNum: 1,
        timestamp: 'NOT_A_VALID_ISO8601_TIMESTAMP',
        values: [],
      };

      const logFile = await createTempLogFile(tempDir, 'test.2025_11_19.log', [
        createLogLineJson('2025-11-19T12:00:00.000Z', 'Valid', 1),
        JSON.stringify(invalidEntry),
        createLogLineJson('2025-11-19T12:01:00.000Z', 'Valid 2', 2),
      ]);

      mockLogFileFinder.setMockFiles([logFile]);

      const dateRange = createDateRange(
        '2025-11-19T00:00:00.000Z',
        '2025-11-19T23:59:59.999Z'
      );

      // WHEN
      const result = await collector.collectInMemory(dateRange, () => true);

      // THEN
      expect(result.lines).toHaveLength(2);
      expect(result.errors).toHaveLength(1);
      expect(result.errors[0].errorType).toBe(
        ProcessingErrorType.INVALID_TIMESTAMP
      );
      expect(result.errors[0].lineNumber).toBe(2);

      // Cleanup
      await cleanupTempDir(tempDir);
    });

    it('GIVEN empty lines THEN should skip them without errors', async () => {
      // GIVEN
      const tempDir = await createTempDir();
      const logFile = await createTempLogFile(tempDir, 'test.2025_11_19.log', [
        createLogLineJson('2025-11-19T12:00:00.000Z', 'Valid 1', 1),
        '', // Empty line
        '   ', // Whitespace only
        createLogLineJson('2025-11-19T12:01:00.000Z', 'Valid 2', 2),
      ]);

      mockLogFileFinder.setMockFiles([logFile]);

      const dateRange = createDateRange(
        '2025-11-19T00:00:00.000Z',
        '2025-11-19T23:59:59.999Z'
      );

      // WHEN
      const result = await collector.collectInMemory(dateRange, () => true);

      // THEN
      expect(result.lines).toHaveLength(2);
      expect(result.errors).toHaveLength(0);

      // Cleanup
      await cleanupTempDir(tempDir);
    });

    it('GIVEN file read error THEN should collect file-level error and continue with other files', async () => {
      // GIVEN
      const tempDir = await createTempDir();
      const validFile = await createTempLogFile(
        tempDir,
        'valid.2025_11_19.log',
        [createLogLineJson('2025-11-19T12:00:00.000Z', 'Valid', 1)]
      );
      const nonExistentFilePath = TestPaths.custom('nonexistent', 'file.log');
      const nonExistentFile = new AbsoluteFilePath(nonExistentFilePath);

      mockLogFileFinder.setMockFiles([validFile, nonExistentFile]);

      const dateRange = createDateRange(
        '2025-11-19T00:00:00.000Z',
        '2025-11-19T23:59:59.999Z'
      );

      // WHEN
      const result = await collector.collectInMemory(dateRange, () => true);

      // THEN
      expect(result.lines).toHaveLength(1);
      expect(result.lines[0].message).toBe('Valid');

      expect(result.errors).toHaveLength(1);
      expect(result.errors[0].errorType).toBe(
        ProcessingErrorType.FILE_READ_ERROR
      );
      expect(result.errors[0].lineNumber).toBeUndefined();
      expect(result.errors[0].filePath.path).toBe(nonExistentFilePath);

      // Cleanup
      await cleanupTempDir(tempDir);
    });

    it('GIVEN multiple log formats (client and server) THEN should parse both', async () => {
      // GIVEN
      const tempDir = await createTempDir();
      const clientLog = {
        clazz: 'ClientClass',
        level: 'info',
        log_level: 'INFO', // Client-specific field
        message: 'Client message',
        origin: 'vsc_main',
        sequenceNum: 1,
        timestamp: '2025-11-19T12:00:00.000Z',
        values: [],
      };

      const serverLog = {
        clazz: 'ServerClass',
        level: 'info',
        // No log_level (server format)
        message: 'Server message',
        origin: 'server',
        sequenceNum: 2,
        timestamp: '2025-11-19T12:01:00.000Z',
        values: [],
      };

      const logFile = await createTempLogFile(tempDir, 'mixed.2025_11_19.log', [
        JSON.stringify(clientLog),
        JSON.stringify(serverLog),
      ]);

      mockLogFileFinder.setMockFiles([logFile]);

      const dateRange = createDateRange(
        '2025-11-19T00:00:00.000Z',
        '2025-11-19T23:59:59.999Z'
      );

      // WHEN
      const result = await collector.collectInMemory(dateRange, () => true);

      // THEN
      expect(result.lines).toHaveLength(2);
      expect(result.lines[0].message).toBe('Client message');
      expect(result.lines[0].log_level).toBe('INFO');
      expect(result.lines[1].message).toBe('Server message');
      expect(result.lines[1].log_level).toBeUndefined();
      expect(result.errors).toHaveLength(0);

      // Cleanup
      await cleanupTempDir(tempDir);
    });

    // ===== Predicate Filtering Tests =====

    it('GIVEN predicate that filters by log level THEN should return only matching entries', async () => {
      // GIVEN
      const tempDir = await createTempDir();
      const logFile = await createTempLogFile(tempDir, 'test.2025_11_19.log', [
        createLogLineJsonWithLevel('2025-11-19T12:00:00.000Z', 'Error msg', 1, 'error'),
        createLogLineJsonWithLevel('2025-11-19T12:01:00.000Z', 'Info msg', 2, 'info'),
        createLogLineJsonWithLevel('2025-11-19T12:02:00.000Z', 'Error msg 2', 3, 'error'),
        createLogLineJsonWithLevel('2025-11-19T12:03:00.000Z', 'Warn msg', 4, 'warn'),
      ]);

      mockLogFileFinder.setMockFiles([logFile]);

      const dateRange = createDateRange(
        '2025-11-19T00:00:00.000Z',
        '2025-11-19T23:59:59.999Z'
      );

      // WHEN - filter for error level only
      const result = await collector.collectInMemory(
        dateRange,
        (line) => line.level === 'error'
      );

      // THEN
      expect(result.lines).toHaveLength(2);
      expect(result.lines[0].message).toBe('Error msg');
      expect(result.lines[1].message).toBe('Error msg 2');
      expect(result.errors).toHaveLength(0);

      // Cleanup
      await cleanupTempDir(tempDir);
    });

    it('GIVEN predicate that filters by class name THEN should return only matching entries', async () => {
      // GIVEN
      const tempDir = await createTempDir();
      const logFile = await createTempLogFile(tempDir, 'test.2025_11_19.log', [
        createLogLineJsonWithClass('2025-11-19T12:00:00.000Z', 'Msg 1', 1, 'UserService'),
        createLogLineJsonWithClass('2025-11-19T12:01:00.000Z', 'Msg 2', 2, 'AuthService'),
        createLogLineJsonWithClass('2025-11-19T12:02:00.000Z', 'Msg 3', 3, 'UserService'),
        createLogLineJsonWithClass('2025-11-19T12:03:00.000Z', 'Msg 4', 4, 'LogService'),
      ]);

      mockLogFileFinder.setMockFiles([logFile]);

      const dateRange = createDateRange(
        '2025-11-19T00:00:00.000Z',
        '2025-11-19T23:59:59.999Z'
      );

      // WHEN - filter for UserService only
      const result = await collector.collectInMemory(
        dateRange,
        (line) => line.clazz === 'UserService'
      );

      // THEN
      expect(result.lines).toHaveLength(2);
      expect(result.lines[0].clazz).toBe('UserService');
      expect(result.lines[1].clazz).toBe('UserService');
      expect(result.errors).toHaveLength(0);

      // Cleanup
      await cleanupTempDir(tempDir);
    });

    it('GIVEN predicate that filters by message pattern THEN should return only matching entries', async () => {
      // GIVEN
      const tempDir = await createTempDir();
      const logFile = await createTempLogFile(tempDir, 'test.2025_11_19.log', [
        createLogLineJson('2025-11-19T12:00:00.000Z', 'User login successful', 1),
        createLogLineJson('2025-11-19T12:01:00.000Z', 'File not found', 2),
        createLogLineJson('2025-11-19T12:02:00.000Z', 'User logout successful', 3),
        createLogLineJson('2025-11-19T12:03:00.000Z', 'Database connection error', 4),
      ]);

      mockLogFileFinder.setMockFiles([logFile]);

      const dateRange = createDateRange(
        '2025-11-19T00:00:00.000Z',
        '2025-11-19T23:59:59.999Z'
      );

      // WHEN - filter for messages containing 'successful'
      const result = await collector.collectInMemory(
        dateRange,
        (line) => line.message.includes('successful')
      );

      // THEN
      expect(result.lines).toHaveLength(2);
      expect(result.lines[0].message).toBe('User login successful');
      expect(result.lines[1].message).toBe('User logout successful');
      expect(result.errors).toHaveLength(0);

      // Cleanup
      await cleanupTempDir(tempDir);
    });

    it('GIVEN complex predicate with multiple conditions THEN should apply all conditions', async () => {
      // GIVEN
      const tempDir = await createTempDir();
      const logFile = await createTempLogFile(tempDir, 'test.2025_11_19.log', [
        createLogLineJsonFull('2025-11-19T12:00:00.000Z', 'Error in auth', 1, 'error', 'AuthService'),
        createLogLineJsonFull('2025-11-19T12:01:00.000Z', 'Error in user', 2, 'error', 'UserService'),
        createLogLineJsonFull('2025-11-19T12:02:00.000Z', 'Info in auth', 3, 'info', 'AuthService'),
        createLogLineJsonFull('2025-11-19T12:03:00.000Z', 'Error in auth again', 4, 'error', 'AuthService'),
      ]);

      mockLogFileFinder.setMockFiles([logFile]);

      const dateRange = createDateRange(
        '2025-11-19T00:00:00.000Z',
        '2025-11-19T23:59:59.999Z'
      );

      // WHEN - filter for error level AND AuthService class
      const result = await collector.collectInMemory(
        dateRange,
        (line) => line.level === 'error' && line.clazz === 'AuthService'
      );

      // THEN
      expect(result.lines).toHaveLength(2);
      expect(result.lines[0].message).toBe('Error in auth');
      expect(result.lines[1].message).toBe('Error in auth again');
      expect(result.errors).toHaveLength(0);

      // Cleanup
      await cleanupTempDir(tempDir);
    });

    it('GIVEN predicate that returns false for all THEN should return empty result', async () => {
      // GIVEN
      const tempDir = await createTempDir();
      const logFile = await createTempLogFile(tempDir, 'test.2025_11_19.log', [
        createLogLineJson('2025-11-19T12:00:00.000Z', 'Message 1', 1),
        createLogLineJson('2025-11-19T12:01:00.000Z', 'Message 2', 2),
        createLogLineJson('2025-11-19T12:02:00.000Z', 'Message 3', 3),
      ]);

      mockLogFileFinder.setMockFiles([logFile]);

      const dateRange = createDateRange(
        '2025-11-19T00:00:00.000Z',
        '2025-11-19T23:59:59.999Z'
      );

      // WHEN - predicate that rejects everything
      const result = await collector.collectInMemory(dateRange, () => false);

      // THEN
      expect(result.lines).toHaveLength(0);
      expect(result.errors).toHaveLength(0);

      // Cleanup
      await cleanupTempDir(tempDir);
    });

    it('GIVEN predicate that filters by client log_level field THEN should work correctly', async () => {
      // GIVEN
      const tempDir = await createTempDir();
      const clientLog1 = {
        clazz: 'ClientClass',
        level: 'error',
        log_level: 'ERROR', // Client-specific field
        message: 'Client error',
        origin: 'vsc_main',
        sequenceNum: 1,
        timestamp: '2025-11-19T12:00:00.000Z',
        values: [],
      };

      const clientLog2 = {
        clazz: 'ClientClass',
        level: 'info',
        log_level: 'INFO',
        message: 'Client info',
        origin: 'vsc_main',
        sequenceNum: 2,
        timestamp: '2025-11-19T12:01:00.000Z',
        values: [],
      };

      const serverLog = {
        clazz: 'ServerClass',
        level: 'error',
        // No log_level (server format)
        message: 'Server error',
        origin: 'server',
        sequenceNum: 3,
        timestamp: '2025-11-19T12:02:00.000Z',
        values: [],
      };

      const logFile = await createTempLogFile(tempDir, 'mixed.2025_11_19.log', [
        JSON.stringify(clientLog1),
        JSON.stringify(clientLog2),
        JSON.stringify(serverLog),
      ]);

      mockLogFileFinder.setMockFiles([logFile]);

      const dateRange = createDateRange(
        '2025-11-19T00:00:00.000Z',
        '2025-11-19T23:59:59.999Z'
      );

      // WHEN - filter for client logs with ERROR log_level
      const result = await collector.collectInMemory(
        dateRange,
        (line) => line.log_level === 'ERROR'
      );

      // THEN
      expect(result.lines).toHaveLength(1);
      expect(result.lines[0].message).toBe('Client error');
      expect(result.lines[0].log_level).toBe('ERROR');
      expect(result.errors).toHaveLength(0);

      // Cleanup
      await cleanupTempDir(tempDir);
    });

    it('GIVEN predicate combined with date range filtering THEN both filters should apply', async () => {
      // GIVEN
      const tempDir = await createTempDir();
      const logFile = await createTempLogFile(tempDir, 'test.2025_11_19.log', [
        createLogLineJsonWithLevel('2025-11-19T11:59:00.000Z', 'Before range error', 1, 'error'),
        createLogLineJsonWithLevel('2025-11-19T12:00:00.000Z', 'In range error', 2, 'error'),
        createLogLineJsonWithLevel('2025-11-19T12:01:00.000Z', 'In range info', 3, 'info'),
        createLogLineJsonWithLevel('2025-11-19T14:00:00.000Z', 'After range error', 4, 'error'),
      ]);

      mockLogFileFinder.setMockFiles([logFile]);

      const dateRange = createDateRange(
        '2025-11-19T12:00:00.000Z',
        '2025-11-19T13:59:59.999Z'
      );

      // WHEN - date range AND error level filter
      const result = await collector.collectInMemory(
        dateRange,
        (line) => line.level === 'error'
      );

      // THEN - should only get errors within date range
      expect(result.lines).toHaveLength(1);
      expect(result.lines[0].message).toBe('In range error');
      expect(result.errors).toHaveLength(0);

      // Cleanup
      await cleanupTempDir(tempDir);
    });
  });
});

// ===== Test Utilities =====

function createDateRange(startIso: string, endIso: string): DateRangeUTC {
  return {
    startMillis: EpochMillis.parseIso8601(startIso)!,
    endMillis: EpochMillis.parseIso8601(endIso)!,
  };
}

function createLogLineJson(
  timestamp: string,
  message: string,
  sequenceNum: number
): string {
  return JSON.stringify({
    clazz: 'TestClass',
    level: 'info',
    message,
    origin: 'vsc_main',
    sequenceNum,
    timestamp,
    values: [],
  });
}

function createLogLineJsonWithLevel(
  timestamp: string,
  message: string,
  sequenceNum: number,
  level: string
): string {
  return JSON.stringify({
    clazz: 'TestClass',
    level,
    message,
    origin: 'vsc_main',
    sequenceNum,
    timestamp,
    values: [],
  });
}

function createLogLineJsonWithClass(
  timestamp: string,
  message: string,
  sequenceNum: number,
  clazz: string
): string {
  return JSON.stringify({
    clazz,
    level: 'info',
    message,
    origin: 'vsc_main',
    sequenceNum,
    timestamp,
    values: [],
  });
}

function createLogLineJsonFull(
  timestamp: string,
  message: string,
  sequenceNum: number,
  level: string,
  clazz: string
): string {
  return JSON.stringify({
    clazz,
    level,
    message,
    origin: 'vsc_main',
    sequenceNum,
    timestamp,
    values: [],
  });
}

async function createTempDir(): Promise<string> {
  const fs = await import('fs/promises');
  const os = await import('os');
  const path = await import('path');

  const tempDir = path.join(os.tmpdir(), `thorg-test-${Date.now()}`);
  await fs.mkdir(tempDir, { recursive: true });
  return tempDir;
}

async function createTempLogFile(
  dir: string,
  filename: string,
  lines: string[]
): Promise<AbsoluteFilePath> {
  const fs = await import('fs/promises');
  const path = await import('path');

  const filePath = path.join(dir, filename);
  await fs.writeFile(filePath, lines.join('\n'), 'utf-8');
  return new AbsoluteFilePath(filePath);
}

async function cleanupTempDir(dir: string): Promise<void> {
  const fs = await import('fs/promises');
  try {
    await fs.rm(dir, { recursive: true, force: true });
  } catch (error) {
    // Ignore cleanup errors in tests
  }
}
