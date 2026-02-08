import { describe, it, expect, beforeEach, afterEach } from 'vitest';
import { CombinedLogsCollectorImpl } from './CombinedLogsCollectorImpl';
import { LogFileFinder } from './LogFileFinder';
import { LogFileProcessor } from './LogFileProcessor';
import { InMemoryLogsCollector } from './InMemoryLogsCollector';
import { LogLineParser } from './readin/LogLineParser';
import { NoOpOutFactory } from '@thorg/core-shared';
import { AbsoluteFilePath } from '../../file/path/AbsoluteFilePath';
import { Directory } from '../../file/directory/Directory';
import { AsgardFile } from '../../file/file/AsgardFile';
import { LogFileBaseName } from '../sink/LogFileBaseName';
import { EpochMillis } from './data/DateRangeUTC';
import { TEST_LOG_FLUSH_DELAY_CONFIG } from './data/LogFlushDelayConfig';
import * as fs from 'fs/promises';
import * as path from 'path';


// Helper function to create complete log entries
function createLogEntry(timestamp: string, message: string, sequenceNum: number = 1) {
  return {
    clazz: 'TestClass',
    level: 'info',
    message,
    origin: 'test',
    sequenceNum,
    timestamp,
    values: [],
  };
}

describe('CombinedLogsCollectorImpl', () => {
  let tmpDir: Directory;
  let logDir: Directory;
  let outputDir: Directory;
  let collector: CombinedLogsCollectorImpl;

  beforeEach(async () => {
    // Create tmp directory structure
    const tmpPath = path.join(
      process.cwd(),
      '.tmp',
      'logs-collector-test',
      `test-${Date.now()}`
    );
    tmpDir = new Directory(new AbsoluteFilePath(tmpPath));
    await tmpDir.mkdirs();

    logDir = tmpDir.resolveDirectory('logs');
    outputDir = tmpDir.resolveDirectory('output');
    await logDir.mkdirs();
    await outputDir.mkdirs();

    // Create collector with dependencies
    const finder = new LogFileFinder([logDir], NoOpOutFactory.INSTANCE);
    const processor = new LogFileProcessor(NoOpOutFactory.INSTANCE);
    const logLineParser = new LogLineParser(NoOpOutFactory.INSTANCE);
    const inMemoryCollector = new InMemoryLogsCollector(finder, logLineParser, NoOpOutFactory.INSTANCE);
    collector = new CombinedLogsCollectorImpl(
      finder,
      processor,
      inMemoryCollector,
      TEST_LOG_FLUSH_DELAY_CONFIG,
      NoOpOutFactory.INSTANCE
    );
  });

  afterEach(async () => {
    // Clean up tmp directory
    try {
      await fs.rm(tmpDir.path.path, { recursive: true, force: true });
    } catch (error) {
      // Ignore cleanup errors
    }
  });

  describe('GIVEN valid log files with successful processing', () => {
    it('THEN should create output file without error suffix', async () => {
      // GIVEN
      const logFile = logDir.resolve('app.2025_11_14.log');
      const logEntries = [
        createLogEntry('2025-11-14T10:00:00.000Z', 'Log entry 1', 1),
        createLogEntry('2025-11-14T11:00:00.000Z', 'Log entry 2', 2),
      ];
      await new AsgardFile(logFile).writeText(
        logEntries.map((e) => JSON.stringify(e)).join('\n')
      );

      const dateRange = {
        startMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T00:00:00.000Z')),
        endMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T23:59:59.999Z')),
      };

      // WHEN
      const result = await collector.collect(dateRange, outputDir);

      // THEN
      expect(result.successCount).toBe(2);
      expect(result.errorCount).toBe(0);
      expect(result.errors).toHaveLength(0);
      expect(result.outputFilePath.path).not.toContain(
        '_HAD_ISSUES_COMBINING'
      );
      expect(await new AsgardFile(result.outputFilePath).existsAsync()).toBe(
        true
      );
    });
  });

  describe('GIVEN log files with processing errors', () => {
    it('THEN should create output file WITH error suffix', async () => {
      // GIVEN - File with malformed entries
      const logFile = logDir.resolve('app.2025_11_14.log');
      const fileContent = [
        JSON.stringify(createLogEntry('2025-11-14T10:00:00.000Z', 'Valid entry', 3)),
        'this is not valid JSON',
        JSON.stringify({ message: 'Missing timestamp' }),
      ].join('\n');
      await new AsgardFile(logFile).writeText(fileContent);

      const dateRange = {
        startMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T00:00:00.000Z')),
        endMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T23:59:59.999Z')),
      };

      // WHEN
      const result = await collector.collect(dateRange, outputDir);

      // THEN
      expect(result.successCount).toBe(1);
      expect(result.errorCount).toBe(2);
      expect(result.errors).toHaveLength(2);
      expect(result.outputFilePath.path).toContain('_HAD_ISSUES_COMBINING');
      expect(await new AsgardFile(result.outputFilePath).existsAsync()).toBe(
        true
      );
    });
  });

  describe('GIVEN no log files matching date range', () => {
    it('THEN should create empty output file', async () => {
      // GIVEN - No log files created
      const dateRange = {
        startMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T00:00:00.000Z')),
        endMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T23:59:59.999Z')),
      };

      // WHEN
      const result = await collector.collect(dateRange, outputDir);

      // THEN
      expect(result.successCount).toBe(0);
      expect(result.errorCount).toBe(0);
      expect(result.errors).toHaveLength(0);
      expect(await new AsgardFile(result.outputFilePath).existsAsync()).toBe(
        true
      );
    });
  });

  describe('GIVEN invalid date range', () => {
    it('THEN should throw CombinedLogsError', async () => {
      // GIVEN - end before start
      const dateRange = {
        startMillis: EpochMillis.fromMillis(Date.parse('2025-11-15T00:00:00.000Z')),
        endMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T00:00:00.000Z')),
      };

      // WHEN/THEN
      await expect(collector.collect(dateRange, outputDir)).rejects.toThrow(
        'Invalid date range'
      );
    });
  });

  describe('GIVEN output directory does not exist', () => {
    it('THEN should create directory and write file', async () => {
      // GIVEN
      const newOutputDir = tmpDir.resolveDirectory('new-output');
      // Don't create the directory - let collector do it

      const logFile = logDir.resolve('app.2025_11_14.log');
      await new AsgardFile(logFile).writeText(
        JSON.stringify(createLogEntry('2025-11-14T10:00:00.000Z', 'Entry', 4))
      );

      const dateRange = {
        startMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T00:00:00.000Z')),
        endMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T23:59:59.999Z')),
      };

      // WHEN
      const result = await collector.collect(dateRange, newOutputDir);

      // THEN
      expect(result.successCount).toBe(1);
      expect(await new AsgardFile(result.outputFilePath).existsAsync()).toBe(
        true
      );
    });
  });

  describe('GIVEN output filename format', () => {
    it('THEN should include date range and collection date', async () => {
      // GIVEN
      const dateRange = {
        startMillis: EpochMillis.fromMillis(1731589800000),
        endMillis: EpochMillis.fromMillis(1731676200000),
      };

      // WHEN
      const result = await collector.collect(dateRange, outputDir);

      // THEN
      const filename = result.outputFilePath.name();
      expect(filename).toMatch(/^combined_logs_1731589800000_1731676200000/);
      expect(filename).toMatch(/\.\d{4}_\d{2}_\d{2}\.log$/);
    });
  });

  describe('GIVEN multiple log files', () => {
    it('THEN should combine all files in order', async () => {
      // GIVEN
      const logFile1 = logDir.resolve('app.2025_11_14.log');
      const logFile2 = logDir.resolve('app.2025_11_14.log.1');

      await new AsgardFile(logFile1).writeText(
        JSON.stringify(createLogEntry('2025-11-14T10:00:00.000Z', 'File 1', 5))
      );
      await new AsgardFile(logFile2).writeText(
        JSON.stringify(createLogEntry('2025-11-14T11:00:00.000Z', 'File 2', 6))
      );

      const dateRange = {
        startMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T00:00:00.000Z')),
        endMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T23:59:59.999Z')),
      };

      // WHEN
      const result = await collector.collect(dateRange, outputDir);

      // THEN
      expect(result.successCount).toBe(2);

      const outputContent = await new AsgardFile(
        result.outputFilePath
      ).readText();
      const lines = outputContent
        .trim()
        .split('\n')
        .filter((line) => line.trim());
      expect(lines).toHaveLength(2);
    });
  });

  describe('GIVEN log entries outside date range', () => {
    it('THEN should filter out entries', async () => {
      // GIVEN
      const logFile = logDir.resolve('app.2025_11_14.log');
      const logEntries = [
        createLogEntry('2025-11-14T09:00:00.000Z', 'Too early', 7),
        createLogEntry('2025-11-14T11:00:00.000Z', 'In range', 8),
        createLogEntry('2025-11-14T15:00:00.000Z', 'Too late', 9),
      ];
      await new AsgardFile(logFile).writeText(
        logEntries.map((e) => JSON.stringify(e)).join('\n')
      );

      const dateRange = {
        startMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T10:00:00.000Z')),
        endMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T14:00:00.000Z')),
      };

      // WHEN
      const result = await collector.collect(dateRange, outputDir);

      // THEN
      expect(result.successCount).toBe(1);

      const outputContent = await new AsgardFile(
        result.outputFilePath
      ).readText();
      const lines = outputContent
        .trim()
        .split('\n')
        .filter((line) => line.trim());
      expect(lines).toHaveLength(1);
      expect(JSON.parse(lines[0]).message).toBe('In range');
    });
  });

  describe('GIVEN output file already exists', () => {
    it('THEN should overwrite existing file silently', async () => {
      // GIVEN: Fixed timestamp range
      const startMillis = 1731585600000; // 2024-11-14T12:00:00.000Z
      const endMillis = 1731589200000;   // 2024-11-14T13:00:00.000Z

      const dateRange = {
        startMillis: EpochMillis.fromMillis(startMillis),
        endMillis: EpochMillis.fromMillis(endMillis),
      };

      // GIVEN: Create a log entry within the date range and collect it first time
      const logFile = logDir.resolve('app.2024_11_14.log'); // Note: 2024 to match the timestamp
      await new AsgardFile(logFile).writeText(
        JSON.stringify(createLogEntry('2024-11-14T12:30:00.000Z', 'First collection', 100))
      );

      // First collection
      const firstResult = await collector.collect(dateRange, outputDir);
      const firstContent = await new AsgardFile(
        firstResult.outputFilePath
      ).readText();
      expect(firstContent).toContain('First collection');

      // GIVEN: Update log file with new content
      await new AsgardFile(logFile).writeText(
        JSON.stringify(createLogEntry('2024-11-14T12:30:00.000Z', 'Second collection', 101))
      );

      // WHEN: Collect again with same date range (same day, same millis = same filename)
      const secondResult = await collector.collect(dateRange, outputDir);

      // THEN: Output file should be overwritten with new content
      expect(secondResult.outputFilePath.path).toBe(
        firstResult.outputFilePath.path
      );
      const secondContent = await new AsgardFile(
        secondResult.outputFilePath
      ).readText();
      expect(secondContent).toContain('Second collection');
      expect(secondContent).not.toContain('First collection');

      // Verify: File was overwritten, not appended
      const lines = secondContent
        .trim()
        .split('\n')
        .filter((line) => line.trim());
      expect(lines).toHaveLength(1);
    });
  });
});
