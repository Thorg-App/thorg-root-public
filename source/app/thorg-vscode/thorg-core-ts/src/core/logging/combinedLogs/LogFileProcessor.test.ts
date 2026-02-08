import { describe, it, expect, beforeEach, afterEach } from 'vitest';
import { LogFileProcessor } from './LogFileProcessor';
import { NoOpOutFactory } from '@thorg/core-shared';
import { AbsoluteFilePath } from '../../file/path/AbsoluteFilePath';
import { Directory } from '../../file/directory/Directory';
import { AsgardFile } from '../../file/file/AsgardFile';
import { EpochMillis } from './data/DateRangeUTC';
import { ProcessingErrorType } from './data/ProcessingResult';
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

describe('LogFileProcessor', () => {
  let tmpDir: Directory;
  let processor: LogFileProcessor;

  beforeEach(async () => {
    // Create tmp directory for test files
    const tmpPath = path.join(
      process.cwd(),
      '.tmp',
      'log-processor-test',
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

  describe('GIVEN valid log entries within date range', () => {
    it('THEN should write entries to output file', async () => {
      // GIVEN
      const inputFile = tmpDir.resolve('input.log');
      const outputFile = tmpDir.resolve('output.log');

      const logEntries = [
        createLogEntry('2025-11-14T10:00:00.000Z', 'Log entry 1', 1),
        createLogEntry('2025-11-14T11:00:00.000Z', 'Log entry 2', 2),
        createLogEntry('2025-11-14T12:00:00.000Z', 'Log entry 3', 3),
      ];

      const fileContent = logEntries
        .map((entry) => JSON.stringify(entry))
        .join('\n');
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
      expect(result.entriesWritten).toBe(3);
      expect(result.filesProcessed).toBe(1);
      expect(result.filesFailed).toBe(0);
      expect(result.linesSkipped).toBe(0);
      expect(result.errors).toHaveLength(0);

      const outputContent = await new AsgardFile(outputFile).readText();
      const outputLines = outputContent
        .trim()
        .split('\n')
        .filter((line) => line.trim());
      expect(outputLines).toHaveLength(3);
    });
  });

  describe('GIVEN log entries outside date range', () => {
    it('THEN should filter out entries', async () => {
      // GIVEN
      const inputFile = tmpDir.resolve('input.log');
      const outputFile = tmpDir.resolve('output.log');

      const logEntries = [
        createLogEntry('2025-11-13T10:00:00.000Z', 'Too early', 1),
        createLogEntry('2025-11-14T10:00:00.000Z', 'In range', 2),
        createLogEntry('2025-11-15T10:00:00.000Z', 'Too late', 3),
      ];

      const fileContent = logEntries
        .map((entry) => JSON.stringify(entry))
        .join('\n');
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
      expect(result.filesProcessed).toBe(1);
      expect(result.filesFailed).toBe(0);
      expect(result.linesSkipped).toBe(0);
      expect(result.errors).toHaveLength(0);

      const outputContent = await new AsgardFile(outputFile).readText();
      const outputLines = outputContent
        .trim()
        .split('\n')
        .filter((line) => line.trim());
      expect(outputLines).toHaveLength(1);
      expect(JSON.parse(outputLines[0]).message).toBe('In range');
    });
  });

  describe('GIVEN malformed JSON lines', () => {
    it('THEN should skip invalid lines and continue', async () => {
      // GIVEN
      const inputFile = tmpDir.resolve('input.log');
      const outputFile = tmpDir.resolve('output.log');

      const fileContent = [
        JSON.stringify(createLogEntry('2025-11-14T10:00:00.000Z', 'Valid 1', 4)),
        'this is not json',
        JSON.stringify(createLogEntry('2025-11-14T11:00:00.000Z', 'Valid 2', 5)),
        '{ invalid json }',
        JSON.stringify(createLogEntry('2025-11-14T12:00:00.000Z', 'Valid 3', 6)),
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
      expect(result.entriesWritten).toBe(3);
      expect(result.filesProcessed).toBe(1);
      expect(result.filesFailed).toBe(0);
      expect(result.linesSkipped).toBe(2);
      expect(result.errors).toHaveLength(2);
      expect(result.errors[0].errorType).toBe(
        ProcessingErrorType.JSON_PARSE_ERROR
      );
      expect(result.errors[1].errorType).toBe(
        ProcessingErrorType.JSON_PARSE_ERROR
      );

      // Verify error summary was appended
      const outputContent = await new AsgardFile(outputFile).readText();
      const lines = outputContent.split('\n');
      const lastNonEmptyLine = lines
        .filter((line) => line.trim())
        .pop() as string;
      const errorSummary = JSON.parse(lastNonEmptyLine);
      expect(errorSummary.errorSummary).toBeDefined();
      expect(errorSummary.errorSummary.totalErrors).toBe(2);
      expect(errorSummary.errorSummary.linesSkipped).toBe(2);
    });
  });

  describe('GIVEN missing timestamp fields', () => {
    it('THEN should skip entries without timestamps', async () => {
      // GIVEN
      const inputFile = tmpDir.resolve('input.log');
      const outputFile = tmpDir.resolve('output.log');

      const fileContent = [
        JSON.stringify(createLogEntry('2025-11-14T10:00:00.000Z', 'Has timestamp', 7)),
        JSON.stringify({ message: 'No timestamp field' }),
        JSON.stringify(createLogEntry('2025-11-14T11:00:00.000Z', 'Has timestamp 2', 8)),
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
      expect(result.entriesWritten).toBe(2);
      expect(result.filesProcessed).toBe(1);
      expect(result.filesFailed).toBe(0);
      expect(result.linesSkipped).toBe(1);
      expect(result.errors).toHaveLength(1);
      expect(result.errors[0].errorType).toBe(
        ProcessingErrorType.MISSING_TIMESTAMP
      );
      expect(result.errors[0].lineNumber).toBe(2);
    });
  });

  describe('GIVEN invalid timestamp format', () => {
    it('THEN should skip entries with invalid timestamps', async () => {
      // GIVEN
      const inputFile = tmpDir.resolve('input.log');
      const outputFile = tmpDir.resolve('output.log');

      const fileContent = [
        JSON.stringify(createLogEntry('2025-11-14T10:00:00.000Z', 'Valid timestamp', 9)),
        JSON.stringify(createLogEntry('not-a-date', 'Invalid format', 10)),
        JSON.stringify(createLogEntry('2025-11-14T11:00:00.000Z', 'Valid timestamp 2', 11)),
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
      expect(result.entriesWritten).toBe(2);
      expect(result.linesSkipped).toBe(1);
      expect(result.errors).toHaveLength(1);
      expect(result.errors[0].errorType).toBe(
        ProcessingErrorType.INVALID_TIMESTAMP
      );
    });
  });

  describe('GIVEN empty input file', () => {
    it('THEN should process successfully with zero entries', async () => {
      // GIVEN
      const inputFile = tmpDir.resolve('input.log');
      const outputFile = tmpDir.resolve('output.log');

      await new AsgardFile(inputFile).writeText('');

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
      expect(result.filesFailed).toBe(0);
      expect(result.linesSkipped).toBe(0);
      expect(result.errors).toHaveLength(0);
    });
  });

  describe('GIVEN empty array of file paths', () => {
    it('THEN should process successfully with zero entries', async () => {
      // GIVEN
      const outputFile = tmpDir.resolve('output.log');

      const dateRange = {
        startMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T00:00:00.000Z')),
        endMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T23:59:59.999Z')),
      };

      // WHEN
      const result = await processor.processAndCombine(
        [],
        dateRange,
        outputFile
      );

      // THEN
      expect(result.entriesWritten).toBe(0);
      expect(result.filesProcessed).toBe(0);
      expect(result.filesFailed).toBe(0);
      expect(result.linesSkipped).toBe(0);
      expect(result.errors).toHaveLength(0);
    });
  });

  describe('GIVEN multiple log files', () => {
    it('THEN should combine all entries in order', async () => {
      // GIVEN
      const inputFile1 = tmpDir.resolve('input1.log');
      const inputFile2 = tmpDir.resolve('input2.log');
      const outputFile = tmpDir.resolve('output.log');

      const file1Content = [
        JSON.stringify(createLogEntry('2025-11-14T10:00:00.000Z', 'File 1 Entry 1', 12)),
        JSON.stringify(createLogEntry('2025-11-14T11:00:00.000Z', 'File 1 Entry 2', 13)),
      ].join('\n');

      const file2Content = [
        JSON.stringify(createLogEntry('2025-11-14T12:00:00.000Z', 'File 2 Entry 1', 14)),
        JSON.stringify(createLogEntry('2025-11-14T13:00:00.000Z', 'File 2 Entry 2', 15)),
      ].join('\n');

      await new AsgardFile(inputFile1).writeText(file1Content);
      await new AsgardFile(inputFile2).writeText(file2Content);

      const dateRange = {
        startMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T00:00:00.000Z')),
        endMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T23:59:59.999Z')),
      };

      // WHEN
      const result = await processor.processAndCombine(
        [inputFile1, inputFile2],
        dateRange,
        outputFile
      );

      // THEN
      expect(result.entriesWritten).toBe(4);
      expect(result.filesProcessed).toBe(2);
      expect(result.filesFailed).toBe(0);

      const outputContent = await new AsgardFile(outputFile).readText();
      const lines = outputContent
        .trim()
        .split('\n')
        .filter((line) => line.trim());
      expect(lines).toHaveLength(4);

      // Verify order is maintained (file 1, then file 2)
      expect(JSON.parse(lines[0]).message).toBe('File 1 Entry 1');
      expect(JSON.parse(lines[1]).message).toBe('File 1 Entry 2');
      expect(JSON.parse(lines[2]).message).toBe('File 2 Entry 1');
      expect(JSON.parse(lines[3]).message).toBe('File 2 Entry 2');
    });
  });

  describe('GIVEN file read error', () => {
    it('THEN should continue processing other files', async () => {
      // GIVEN
      const goodFile = tmpDir.resolve('good.log');
      const badFile = tmpDir.resolve('nonexistent.log'); // doesn't exist
      const outputFile = tmpDir.resolve('output.log');

      const goodContent = [
        JSON.stringify(createLogEntry('2025-11-14T10:00:00.000Z', 'Good entry', 16)),
      ].join('\n');

      await new AsgardFile(goodFile).writeText(goodContent);

      const dateRange = {
        startMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T00:00:00.000Z')),
        endMillis: EpochMillis.fromMillis(Date.parse('2025-11-14T23:59:59.999Z')),
      };

      // WHEN
      const result = await processor.processAndCombine(
        [goodFile, badFile],
        dateRange,
        outputFile
      );

      // THEN
      expect(result.entriesWritten).toBe(1);
      expect(result.filesProcessed).toBe(1);
      expect(result.filesFailed).toBe(1);
      expect(result.errors).toHaveLength(1);
      expect(result.errors[0].errorType).toBe(
        ProcessingErrorType.FILE_READ_ERROR
      );
      expect(result.errors[0].lineNumber).toBeUndefined();
    });
  });

  describe('GIVEN output directory does not exist', () => {
    it('THEN should create directory and write file', async () => {
      // GIVEN
      const inputFile = tmpDir.resolve('input.log');
      const outputDir = tmpDir.resolve('nested/subdir');
      const outputFile = new AbsoluteFilePath(
        path.join(outputDir.path, 'output.log')
      );

      const fileContent = [
        JSON.stringify(createLogEntry('2025-11-14T10:00:00.000Z', 'Entry', 17)),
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
      expect(await new AsgardFile(outputFile).existsAsync()).toBe(true);
    });
  });
});
