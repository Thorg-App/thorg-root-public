import { Out, OutFactory, Val, ValType, ValError } from '@thorg/core-shared';
import { DateRangeUTC } from './data/DateRangeUTC';
import { LogFileFinder } from './LogFileFinder';
import { LogLineParser } from './readin/LogLineParser';
import {
  CollectInMemoryResult,
  CollectionError,
} from './readin/data/CollectInMemoryResult';
import { ReadInLogLine } from './readin/data/ReadInLogLine';
import { AbsoluteFilePath } from '../../file/path/AbsoluteFilePath';
import { createReadStream } from 'fs';
import * as readline from 'readline';
import { ProcessingErrorType } from './data/ProcessingResult';

/**
 * Collects and parses logs into memory for programmatic access.
 *
 * ⚠️ MEMORY WARNING: All matching logs are loaded into memory.
 * Best for recent/focused date ranges (hours to days).
 * Large date ranges (weeks/months) may consume significant memory.
 *
 * Strategy:
 * - Finds log files matching date range
 * - Reads files line-by-line (no full file loading)
 * - Parses and filters entries in memory
 * - Returns sorted array of typed log lines
 * - Follows partial success model (continues on errors)
 *
 * Single Responsibility: Coordinate in-memory log collection workflow
 */
export class InMemoryLogsCollector {
  private readonly out: Out;

  constructor(
    private readonly logFileFinder: LogFileFinder,
    private readonly logLineParser: LogLineParser,
    outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('InMemoryLogsCollector');
  }

  /**
   * Collects logs into memory for the specified date range.
   *
   * @param dateRange UTC timestamp range (inclusive) for log collection
   * @param predicate Filter function to select specific log lines (applied after date range filtering)
   * @returns CollectInMemoryResult with parsed log lines and errors
   */
  async collectInMemory(
    dateRange: DateRangeUTC,
    predicate: (line: ReadInLogLine) => boolean
  ): Promise<CollectInMemoryResult> {
    this.out.infoNoWaiting(
      'Starting in-memory log collection',
      dateRange.startMillis.toVal('start-millis'),
      dateRange.endMillis.toVal('end-millis')
    );

    // 1. Find log files
    const logFiles = await this.logFileFinder.findLogFiles(dateRange);

    if (logFiles.length === 0) {
      this.out.warnNoWaiting(
        'No log files found for date range',
        dateRange.startMillis.toVal('start-millis'),
        dateRange.endMillis.toVal('end-millis')
      );

      return {
        lines: Object.freeze([]),
        errors: Object.freeze([]),
        dateRange,
      };
    }

    // 2. Collect lines from all files
    const collectedLines: ReadInLogLine[] = [];
    const collectedErrors: CollectionError[] = [];

    for (const logFilePath of logFiles) {
      try {
        const fileResult = await this.collectFromFile(
          logFilePath,
          dateRange,
          predicate
        );

        collectedLines.push(...fileResult.lines);
        collectedErrors.push(...fileResult.errors);
      } catch (error) {
        // File-level error - log and continue with next file
        collectedErrors.push({
          filePath: logFilePath,
          lineNumber: undefined,
          errorType: ProcessingErrorType.FILE_READ_ERROR,
          message: error instanceof Error ? error.message : String(error),
        });

        this.out.errorNoWaiting(
          'Failed to collect from log file',
          new Val(logFilePath.path, ValType.FILE_PATH, 'log-file'),
          new ValError(error, 'file-error')
        );
      }
    }

    // 3. Sort by timestamp (ascending)
    collectedLines.sort((a, b) => a.timestamp.millis - b.timestamp.millis);

    this.out.infoNoWaiting(
      'Completed in-memory log collection',
      new Val(collectedLines.length, ValType.COUNT, 'lines-collected'),
      new Val(collectedErrors.length, ValType.COUNT, 'errors-encountered')
    );

    return {
      lines: Object.freeze(collectedLines),
      errors: Object.freeze(collectedErrors),
      dateRange,
    };
  }

  /**
   * Collects log lines from a single file.
   *
   * @param logFilePath File to read
   * @param dateRange Date range for filtering
   * @param predicate Filter function to select specific log lines
   * @returns Parsed lines and errors from this file
   */
  private async collectFromFile(
    logFilePath: AbsoluteFilePath,
    dateRange: DateRangeUTC,
    predicate: (line: ReadInLogLine) => boolean
  ): Promise<{ lines: ReadInLogLine[]; errors: CollectionError[] }> {
    const lines: ReadInLogLine[] = [];
    const errors: CollectionError[] = [];

    const fileStream = createReadStream(logFilePath.path, {
      encoding: 'utf-8',
    });

    const rl = readline.createInterface({
      input: fileStream,
      crlfDelay: Infinity, // Handle both \n and \r\n
    });

    let lineNumber = 0;

    for await (const line of rl) {
      lineNumber++;

      if (!line.trim()) {
        continue; // Skip empty lines
      }

      // Parse line
      const parseResult = this.logLineParser.parseLine(
        line,
        logFilePath,
        lineNumber
      );

      if (!parseResult.success) {
        // Parsing error - collect error and continue
        errors.push({
          filePath: logFilePath,
          lineNumber,
          errorType: parseResult.error.errorType,
          message: parseResult.error.message,
        });
        continue;
      }

      const logLine = parseResult.logLine;

      // Filter by date range (inclusive) and predicate
      if (
        logLine.timestamp.isWithinRange(
          dateRange.startMillis,
          dateRange.endMillis
        ) &&
        predicate(logLine)
      ) {
        lines.push(logLine);
      }
      // else: filtered out by timestamp or predicate (not an error)
    }

    return { lines, errors };
  }
}
