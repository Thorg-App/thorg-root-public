import { describe, it, expect, beforeEach, afterEach } from 'vitest';
import { LogFileProcessor } from './LogFileProcessor';
import { NoOpOutFactory } from '@thorg/core-shared';
import { AbsoluteFilePath } from '../../file/path/AbsoluteFilePath';
import { Directory } from '../../file/directory/Directory';
import { AsgardFile } from '../../file/file/AsgardFile';
import { EpochMillis } from './data/DateRangeUTC';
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

describe('LogFileProcessor Integration Tests', () => {
  let tmpDir: Directory;
  let processor: LogFileProcessor;

  beforeEach(async () => {
    // Create tmp directory for test files
    const tmpPath = path.join(
      process.cwd(),
      '.tmp',
      'log-processor-integtest',
      `test-${Date.now()}`
    );
    tmpDir = new Directory(new AbsoluteFilePath(tmpPath));
    await tmpDir.mkdirs();

    processor = new LogFileProcessor(NoOpOutFactory.INSTANCE);
  });

  afterEach(async () => {
    // Clean up tmp directory
    try {
      await fs.rm(tmpDir.path.path, { recursive: true, force: true });
    } catch (error) {
      // Ignore cleanup errors
    }
  });

  describe('GIVEN realistic log files with mixed content', () => {
    it('THEN should combine valid entries and report errors', async () => {
      // GIVEN - Create realistic log files with various issues
      const file1 = tmpDir.resolve('app.2025_11_14.log');
      const file2 = tmpDir.resolve('app.2025_11_14.log.1');
      const file3 = tmpDir.resolve('app.2025_11_15.log');
      const outputFile = tmpDir.resolve('combined.log');

      // File 1: Mix of good and bad entries
      const file1Content = [
        JSON.stringify(createLogEntry('2025-11-14T09:00:00.000Z', 'Application started', 1)),
        JSON.stringify(createLogEntry('2025-11-14T10:00:00.000Z', 'Processing request', 2)),
        'this line is corrupted and not valid JSON',
        JSON.stringify(createLogEntry('2025-11-14T11:00:00.000Z', 'Error occurred', 3)),
        JSON.stringify({ message: 'Missing timestamp' }), // No timestamp
      ].join('\n');

      // File 2: All valid entries
      const file2Content = [
        JSON.stringify(createLogEntry('2025-11-14T12:00:00.000Z', 'User login', 4)),
        JSON.stringify(createLogEntry('2025-11-14T13:00:00.000Z', 'Slow query detected', 5)),
      ].join('\n');

      // File 3: Has entries outside date range
      const file3Content = [
        JSON.stringify(createLogEntry('2025-11-15T10:00:00.000Z', 'Next day entry', 6)),
      ].join('\n');

      await new AsgardFile(file1).writeText(file1Content);
      await new AsgardFile(file2).writeText(file2Content);
      await new AsgardFile(file3).writeText(file3Content);

      const dateRange = {
        startMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T00:00:00.000Z')),
        endMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T23:59:59.999Z')),
      };

      // WHEN
      const result = await processor.processAndCombine(
        [file1, file2, file3],
        dateRange,
        outputFile
      );

      // THEN
      expect(result.entriesWritten).toBe(5); // 3 from file1, 2 from file2, 0 from file3
      expect(result.filesProcessed).toBe(3);
      expect(result.filesFailed).toBe(0);
      expect(result.linesSkipped).toBe(2); // 1 corrupted + 1 missing timestamp
      expect(result.errors).toHaveLength(2);

      // Verify output file content
      const outputContent = await new AsgardFile(outputFile).readText();
      const lines = outputContent.split('\n');

      // Should have 5 log entries + 1 empty line + 1 error summary
      const logEntries = lines
        .filter((line) => line.trim())
        .filter((line) => !line.includes('errorSummary'));
      expect(logEntries).toHaveLength(5);

      // Verify error summary exists
      const lastNonEmptyLine = lines
        .filter((line) => line.trim())
        .pop() as string;
      const errorSummary = JSON.parse(lastNonEmptyLine);
      expect(errorSummary.errorSummary).toBeDefined();
      expect(errorSummary.errorSummary.totalErrors).toBe(2);
      expect(errorSummary.errorSummary.filesProcessed).toBe(3);
      expect(errorSummary.errorSummary.filesFailed).toBe(0);
      expect(errorSummary.errorSummary.linesSkipped).toBe(2);
      expect(errorSummary.errorSummary.errors).toHaveLength(2);
    });
  });

  describe('GIVEN large log file', () => {
    it('THEN should process without memory issues', async () => {
      // GIVEN - Create a large log file with 10,000 entries
      const inputFile = tmpDir.resolve('large.log');
      const outputFile = tmpDir.resolve('output.log');

      const entryCount = 10000;
      const entries: string[] = [];

      for (let i = 0; i < entryCount; i++) {
        const timestamp = new Date(
          Date.parse('2025-11-14T00:00:00.000Z') + i * 1000
        ).toISOString();
        entries.push(
          JSON.stringify(createLogEntry(timestamp, `Entry ${i}`, i + 1))
        );
      }

      await new AsgardFile(inputFile).writeText(entries.join('\n'));

      const dateRange = {
        startMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T00:00:00.000Z')),
        endMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T23:59:59.999Z')),
      };

      // WHEN
      const result = await processor.processAndCombine(
        [inputFile],
        dateRange,
        outputFile
      );

      // THEN
      expect(result.entriesWritten).toBe(entryCount);
      expect(result.filesProcessed).toBe(1);
      expect(result.filesFailed).toBe(0);
      expect(result.linesSkipped).toBe(0);
      expect(result.errors).toHaveLength(0);

      // Verify output file has correct number of lines
      const outputContent = await new AsgardFile(outputFile).readText();
      const outputLines = outputContent
        .trim()
        .split('\n')
        .filter((line) => line.trim());
      expect(outputLines).toHaveLength(entryCount);
    });
  });

  describe('GIVEN file with only errors', () => {
    it('THEN should produce empty output with error summary', async () => {
      // GIVEN
      const inputFile = tmpDir.resolve('all-bad.log');
      const outputFile = tmpDir.resolve('output.log');

      const fileContent = [
        'not json',
        'also not json',
        JSON.stringify({ message: 'no timestamp' }),
        '{ invalid }',
      ].join('\n');

      await new AsgardFile(inputFile).writeText(fileContent);

      const dateRange = {
        startMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T00:00:00.000Z')),
        endMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T23:59:59.999Z')),
      };

      // WHEN
      const result = await processor.processAndCombine(
        [inputFile],
        dateRange,
        outputFile
      );

      // THEN
      expect(result.entriesWritten).toBe(0);
      expect(result.filesProcessed).toBe(1);
      expect(result.linesSkipped).toBe(4);
      expect(result.errors).toHaveLength(4);

      // Verify error summary was appended
      const outputContent = await new AsgardFile(outputFile).readText();
      expect(outputContent).toContain('errorSummary');

      const lines = outputContent
        .split('\n')
        .filter((line) => line.trim());
      const errorSummary = JSON.parse(lines[0]);
      expect(errorSummary.errorSummary.totalErrors).toBe(4);
      expect(errorSummary.errorSummary.errors).toHaveLength(4);
    });
  });

  describe('GIVEN entries at exact boundary timestamps', () => {
    it('THEN should include boundary timestamps (inclusive range)', async () => {
      // GIVEN
      const inputFile = tmpDir.resolve('boundary.log');
      const outputFile = tmpDir.resolve('output.log');

      const startTime = '2025-11-14T10:00:00.000Z';
      const endTime = '2025-11-14T12:00:00.000Z';

      const fileContent = [
        JSON.stringify(createLogEntry('2025-11-14T09:59:59.999Z', 'Before start', 1)),
        JSON.stringify(createLogEntry(startTime, 'At start', 2)),
        JSON.stringify(createLogEntry('2025-11-14T11:00:00.000Z', 'In middle', 3)),
        JSON.stringify(createLogEntry(endTime, 'At end', 4)),
        JSON.stringify(createLogEntry('2025-11-14T12:00:00.001Z', 'After end', 5)),
      ].join('\n');

      await new AsgardFile(inputFile).writeText(fileContent);

      const dateRange = {
        startMillis: EpochMillis.fromMillis(Date.parse(startTime)),
        endMillis: EpochMillis.fromMillis(Date.parse(endTime)),
      };

      // WHEN
      const result = await processor.processAndCombine(
        [inputFile],
        dateRange,
        outputFile
      );

      // THEN - Should include start and end boundaries
      expect(result.entriesWritten).toBe(3);

      const outputContent = await new AsgardFile(outputFile).readText();
      const lines = outputContent
        .trim()
        .split('\n')
        .filter((line) => line.trim());
      const messages = lines.map((line) => JSON.parse(line).message);
      expect(messages).toEqual(['At start', 'In middle', 'At end']);
    });
  });

  describe('GIVEN multiple files with partial failures', () => {
    it('THEN should combine successful files and report failures', async () => {
      // GIVEN
      const goodFile1 = tmpDir.resolve('good1.log');
      const badFile = tmpDir.resolve('nonexistent.log');
      const goodFile2 = tmpDir.resolve('good2.log');
      const outputFile = tmpDir.resolve('output.log');

      await new AsgardFile(goodFile1).writeText(
        JSON.stringify(createLogEntry('2025-11-14T10:00:00.000Z', 'Good 1', 4))
      );

      await new AsgardFile(goodFile2).writeText(
        JSON.stringify(createLogEntry('2025-11-14T11:00:00.000Z', 'Good 2', 5))
      );

      const dateRange = {
        startMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T00:00:00.000Z')),
        endMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T23:59:59.999Z')),
      };

      // WHEN
      const result = await processor.processAndCombine(
        [goodFile1, badFile, goodFile2],
        dateRange,
        outputFile
      );

      // THEN
      expect(result.entriesWritten).toBe(2);
      expect(result.filesProcessed).toBe(2);
      expect(result.filesFailed).toBe(1);
      expect(result.errors).toHaveLength(1);

      // Verify error summary includes file failure
      const outputContent = await new AsgardFile(outputFile).readText();
      const lines = outputContent
        .split('\n')
        .filter((line) => line.trim());
      const errorSummary = JSON.parse(lines[lines.length - 1]);
      expect(errorSummary.errorSummary.filesFailed).toBe(1);
    });
  });

  describe('GIVEN entries with various timestamp formats', () => {
    it('THEN should handle ISO8601 variations', async () => {
      // GIVEN
      const inputFile = tmpDir.resolve('timestamps.log');
      const outputFile = tmpDir.resolve('output.log');

      const fileContent = [
        JSON.stringify(createLogEntry('2025-11-14T10:00:00.000Z', 'With milliseconds and Z', 6)),
        JSON.stringify(createLogEntry('2025-11-14T10:00:00Z', 'Without milliseconds', 7)),
        JSON.stringify(createLogEntry('2025-11-14T10:00:00.123Z', 'With different milliseconds', 8)),
      ].join('\n');

      await new AsgardFile(inputFile).writeText(fileContent);

      const dateRange = {
        startMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T00:00:00.000Z')),
        endMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T23:59:59.999Z')),
      };

      // WHEN
      const result = await processor.processAndCombine(
        [inputFile],
        dateRange,
        outputFile
      );

      // THEN - All valid ISO8601 formats should be parsed
      expect(result.entriesWritten).toBe(3);
      expect(result.linesSkipped).toBe(0);
      expect(result.errors).toHaveLength(0);
    });
  });

  describe('GIVEN existing output file', () => {
    it('THEN should overwrite with new content', async () => {
      // GIVEN
      const inputFile = tmpDir.resolve('input.log');
      const outputFile = tmpDir.resolve('output.log');

      // Write some existing content
      await new AsgardFile(outputFile).writeText('old content\nshould be gone');

      const fileContent = [
        JSON.stringify(createLogEntry('2025-11-14T10:00:00.000Z', 'New entry', 9)),
      ].join('\n');

      await new AsgardFile(inputFile).writeText(fileContent);

      const dateRange = {
        startMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T00:00:00.000Z')),
        endMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T23:59:59.999Z')),
      };

      // WHEN
      const result = await processor.processAndCombine(
        [inputFile],
        dateRange,
        outputFile
      );

      // THEN
      expect(result.entriesWritten).toBe(1);

      const outputContent = await new AsgardFile(outputFile).readText();
      expect(outputContent).not.toContain('old content');
      expect(outputContent).toContain('New entry');
    });
  });
});
