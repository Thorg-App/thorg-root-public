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

describe('CombinedLogsCollectorImpl Integration Tests', () => {
  let tmpDir: Directory;
  let logDir: Directory;
  let outputDir: Directory;
  let collector: CombinedLogsCollectorImpl;

  beforeEach(async () => {
    // Create tmp directory structure
    const tmpPath = path.join(
      process.cwd(),
      '.tmp',
      'logs-collector-integtest',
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

  describe('GIVEN end-to-end realistic scenario', () => {
    it('THEN should collect logs across multiple days with rotation', async () => {
      // GIVEN - Realistic multi-day log files with rotation
      const files = [
        {
          name: 'app.2025_11_14.log',
          entries: [
            createLogEntry('2025-11-14T08:00:00.000Z', 'Day 1 start', 1),
            createLogEntry('2025-11-14T12:00:00.000Z', 'Day 1 middle', 2),
          ],
        },
        {
          name: 'app.2025_11_14.log.1',
          entries: [
            createLogEntry('2025-11-14T20:00:00.000Z', 'Day 1 evening', 3),
          ],
        },
        {
          name: 'app.2025_11_15.log',
          entries: [
            createLogEntry('2025-11-15T09:00:00.000Z', 'Day 2 start', 4),
            createLogEntry('2025-11-15T15:00:00.000Z', 'Day 2 error', 5),
          ],
        },
        {
          name: 'app.2025_11_16.log',
          entries: [
            createLogEntry('2025-11-16T10:00:00.000Z', 'Day 3 start', 6),
          ],
        },
      ];

      // Create all files
      for (const file of files) {
        const filePath = logDir.resolve(file.name);
        const content = file.entries
          .map((e) => JSON.stringify(e))
          .join('\n');
        await new AsgardFile(filePath).writeText(content);
      }

      const dateRange = {
        startMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T00:00:00.000Z')),
        endMillis: EpochMillis.fromMillis(Date.parse('2025-11-15T23:59:59.999Z')),
      };

      // WHEN
      const result = await collector.collect(dateRange, outputDir);

      // THEN
      expect(result.successCount).toBe(5); // 3 from day 1, 2 from day 2
      expect(result.errorCount).toBe(0);
      expect(result.errors).toHaveLength(0);
      expect(result.outputFilePath.path).not.toContain(
        '_HAD_ISSUES_COMBINING'
      );

      const outputContent = await new AsgardFile(
        result.outputFilePath
      ).readText();
      const lines = outputContent
        .trim()
        .split('\n')
        .filter((line) => line.trim());
      expect(lines).toHaveLength(5);

      // Verify order is maintained
      const entries = lines.map((line) => JSON.parse(line));
      expect(entries[0].message).toBe('Day 1 start');
      expect(entries[1].message).toBe('Day 1 middle');
      expect(entries[2].message).toBe('Day 1 evening');
      expect(entries[3].message).toBe('Day 2 start');
      expect(entries[4].message).toBe('Day 2 error');
    });
  });

  describe('GIVEN mixed valid and invalid entries', () => {
    it('THEN should collect valid entries and report errors', async () => {
      // GIVEN
      const logFile = logDir.resolve('app.2025_11_14.log');
      const fileContent = [
        JSON.stringify(createLogEntry('2025-11-14T10:00:00.000Z', 'Valid 1', 1)),
        'corrupted line',
        JSON.stringify(createLogEntry('2025-11-14T11:00:00.000Z', 'Valid 2', 2)),
        JSON.stringify({ message: 'No timestamp' }),
        JSON.stringify(createLogEntry('2025-11-14T12:00:00.000Z', 'Valid 3', 3)),
      ].join('\n');

      await new AsgardFile(logFile).writeText(fileContent);

      const dateRange = {
        startMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T00:00:00.000Z')),
        endMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T23:59:59.999Z')),
      };

      // WHEN
      const result = await collector.collect(dateRange, outputDir);

      // THEN
      expect(result.successCount).toBe(3);
      expect(result.errorCount).toBe(2);
      expect(result.errors).toHaveLength(2);
      expect(result.outputFilePath.path).toContain('_HAD_ISSUES_COMBINING');

      // Verify error summary was appended
      const outputContent = await new AsgardFile(
        result.outputFilePath
      ).readText();
      expect(outputContent).toContain('errorSummary');

      const lines = outputContent.split('\n');
      const lastNonEmptyLine = lines
        .filter((line) => line.trim())
        .pop() as string;
      const errorSummary = JSON.parse(lastNonEmptyLine);
      expect(errorSummary.errorSummary).toBeDefined();
      expect(errorSummary.errorSummary.totalErrors).toBe(2);
    });
  });

  describe('GIVEN multiple log directories', () => {
    it('THEN should scan all directories', async () => {
      // GIVEN
      const logDir2 = tmpDir.resolveDirectory('logs2');
      await logDir2.mkdirs();

      await new AsgardFile(logDir.resolve('app.2025_11_14.log')).writeText(
        JSON.stringify(createLogEntry('2025-11-14T10:00:00.000Z', 'From dir 1', 4))
      );

      await new AsgardFile(logDir2.resolve('app.2025_11_14.log')).writeText(
        JSON.stringify(createLogEntry('2025-11-14T11:00:00.000Z', 'From dir 2', 5))
      );

      // Create collector with multiple directories
      const finder = new LogFileFinder([logDir, logDir2], NoOpOutFactory.INSTANCE);
      const processor = new LogFileProcessor(NoOpOutFactory.INSTANCE);
      const logLineParser = new LogLineParser(NoOpOutFactory.INSTANCE);
      const inMemoryCollector = new InMemoryLogsCollector(finder, logLineParser, NoOpOutFactory.INSTANCE);
      const multiDirCollector = new CombinedLogsCollectorImpl(
        finder,
        processor,
        inMemoryCollector,
        TEST_LOG_FLUSH_DELAY_CONFIG,
        NoOpOutFactory.INSTANCE
      );

      const dateRange = {
        startMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T00:00:00.000Z')),
        endMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T23:59:59.999Z')),
      };

      // WHEN
      const result = await multiDirCollector.collect(dateRange, outputDir);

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

  describe('GIVEN large dataset', () => {
    it('THEN should handle efficiently', async () => {
      // GIVEN - 1000 entries
      const entryCount = 1000;
      const entries: string[] = [];

      for (let i = 0; i < entryCount; i++) {
        const timestamp = new Date(
          Date.parse('2025-11-14T00:00:00.000Z') + i * 10000
        ).toISOString();
        entries.push(
          JSON.stringify(createLogEntry(timestamp, `Entry ${i}`, i + 1))
        );
      }

      const logFile = logDir.resolve('app.2025_11_14.log');
      await new AsgardFile(logFile).writeText(entries.join('\n'));

      const dateRange = {
        startMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T00:00:00.000Z')),
        endMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T23:59:59.999Z')),
      };

      // WHEN
      const result = await collector.collect(dateRange, outputDir);

      // THEN
      expect(result.successCount).toBe(entryCount);
      expect(result.errorCount).toBe(0);
    });
  });

  describe('GIVEN date range with no matching files', () => {
    it('THEN should create empty output without error suffix', async () => {
      // GIVEN - Create files outside the date range
      await new AsgardFile(logDir.resolve('app.2025_11_10.log')).writeText(
        JSON.stringify(createLogEntry('2025-11-10T10:00:00.000Z', 'Old entry', 6))
      );

      const dateRange = {
        startMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T00:00:00.000Z')),
        endMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T23:59:59.999Z')),
      };

      // WHEN
      const result = await collector.collect(dateRange, outputDir);

      // THEN
      expect(result.successCount).toBe(0);
      expect(result.errorCount).toBe(0);
      expect(result.outputFilePath.path).not.toContain(
        '_HAD_ISSUES_COMBINING'
      );
    });
  });

  describe('GIVEN concurrent collections', () => {
    it('THEN should handle independently', async () => {
      // GIVEN
      const logFile = logDir.resolve('app.2025_11_14.log');
      await new AsgardFile(logFile).writeText(
        JSON.stringify(createLogEntry('2025-11-14T10:00:00.000Z', 'Entry', 7))
      );

      const dateRange = {
        startMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T00:00:00.000Z')),
        endMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T23:59:59.999Z')),
      };

      // WHEN - Run two collections concurrently
      const [result1, result2] = await Promise.all([
        collector.collect(dateRange, outputDir),
        collector.collect(dateRange, outputDir),
      ]);

      // THEN - Both should succeed and produce different files
      expect(result1.successCount).toBe(1);
      expect(result2.successCount).toBe(1);
      expect(await new AsgardFile(result1.outputFilePath).existsAsync()).toBe(
        true
      );
      expect(await new AsgardFile(result2.outputFilePath).existsAsync()).toBe(
        true
      );
    });
  });
});
