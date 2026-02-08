import { IDirectory } from '../../file/directory/Directory';
import { delay, Out, OutFactory, Val, ValType } from '@thorg/core-shared';
import { DateRangeUTC, isValidDateRange } from './data/DateRangeUTC';
import { CombinedLogsFileResult } from './data/CombinedLogsFileResult';
import { LogFileFinder } from './LogFileFinder';
import { LogFileProcessor } from './LogFileProcessor';
import { CombinedLogsError } from './data/CombinedLogsError';
import { CombinedLogsCollector } from "./CombinedLogsCollector";
import { CollectInMemoryResult } from './readin/data/CollectInMemoryResult';
import { ReadInLogLine } from './readin/data/ReadInLogLine';
import { InMemoryLogsCollector } from './InMemoryLogsCollector';
import { LogFlushDelayConfig } from './data/LogFlushDelayConfig';

/**
 * Orchestrates the combined logs collection process.
 *
 * Coordinates LogFileFinder and LogFileProcessor to:
 * 1. Find log files matching the date range
 * 2. Process and combine them into a single output file
 * 3. Generate output filename with error suffix if needed
 * 4. Return collection result with metadata
 *
 * Single Responsibility: Coordinate the collection workflow
 */
export class CombinedLogsCollectorImpl implements CombinedLogsCollector {
  private readonly out: Out;

  constructor(
    private readonly logFileFinder: LogFileFinder,
    private readonly logFileProcessor: LogFileProcessor,
    private readonly inMemoryLogsCollector: InMemoryLogsCollector,
    private readonly logFlushDelayConfig: LogFlushDelayConfig,
    outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('CombinedLogsCollectorImpl');
  }

  /**
   * Collects and combines logs from the specified date range.
   *
   * @param dateRange UTC timestamp range (inclusive) for log collection
   * @param outputDirectory Directory where combined log file will be written
   * @returns CombinedLogsFileResult with output file path and processing metadata
   * @throws CombinedLogsError if date range is invalid or output directory cannot be created
   */
  async collect(
    dateRange: DateRangeUTC,
    outputDirectory: IDirectory
  ): Promise<CombinedLogsFileResult> {
    await delay(this.logFlushDelayConfig.collectDelayMillis);

    // Early validation: date range
    if (!isValidDateRange(dateRange)) {
      throw new CombinedLogsError({
        message: 'Invalid date range - end must be >= start',
        values: [
          dateRange.startMillis.toVal('start-millis'),
          dateRange.endMillis.toVal('end-millis'),
        ],
      });
    }

    // Early validation: output directory
    await outputDirectory.mkdirs();

    this.out.infoNoWaiting(
      'Starting combined logs collection',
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
    }

    // 2. Generate output filename (initially without error suffix)
    // We'll determine hasErrors after processing
    const tempOutputFileName = this.generateOutputFileName(dateRange, false);
    const tempOutputFilePath = outputDirectory.resolve(tempOutputFileName);

    // 3. Process and combine
    const processingResult = await this.logFileProcessor.processAndCombine(
      logFiles,
      dateRange,
      tempOutputFilePath
    );

    // 4. Determine if we had errors and rename file if needed
    const hasErrors =
      processingResult.errors.length > 0 || processingResult.filesFailed > 0;

    let finalOutputFilePath = tempOutputFilePath;

    if (hasErrors) {
      // Rename file to include error suffix
      const errorFileName = this.generateOutputFileName(dateRange, true);
      finalOutputFilePath = outputDirectory.resolve(errorFileName);

      // Rename the file
      const fs = await import('fs/promises');
      await fs.rename(tempOutputFilePath.path, finalOutputFilePath.path);

      this.out.infoNoWaiting(
        'Renamed output file to indicate issues during collection',
        new Val(finalOutputFilePath.path, ValType.FILE_PATH, 'output-file')
      );
    }

    // 5. Build result
    const result: CombinedLogsFileResult = {
      outputFilePath: finalOutputFilePath,
      successCount: processingResult.entriesWritten,
      errorCount: processingResult.linesSkipped + processingResult.filesFailed,
      errors: processingResult.errors,
    };

    this.out.infoNoWaiting(
      'Completed combined logs collection',
      new Val(result.successCount, ValType.COUNT, 'success-count'),
      new Val(result.errorCount, ValType.COUNT, 'error-count'),
      new Val(finalOutputFilePath.path, ValType.FILE_PATH, 'output-file')
    );

    return result;
  }

  /**
   * Collects logs into memory for programmatic access.
   *
   * ⚠️ MEMORY WARNING: All matching logs are loaded into memory.
   * Best for recent/focused date ranges (hours to days).
   * Large date ranges (weeks/months) may consume significant memory.
   *
   * @param dateRange UTC timestamp range (inclusive) for log collection
   * @param predicate Filter function to select specific log lines (applied after date range filtering)
   * @returns CollectInMemoryResult with parsed log lines and errors
   * @throws CombinedLogsError if date range is invalid
   */
  async collectInMemory(
    dateRange: DateRangeUTC,
    predicate: (line: ReadInLogLine) => boolean
  ): Promise<CollectInMemoryResult> {
    await delay(this.logFlushDelayConfig.collectInMemoryDelayMillis);

    // Early validation: date range
    if (!isValidDateRange(dateRange)) {
      throw new CombinedLogsError({
        message: 'Invalid date range - end must be >= start',
        values: [
          dateRange.startMillis.toVal('start-millis'),
          dateRange.endMillis.toVal('end-millis'),
        ],
      });
    }

    return await this.inMemoryLogsCollector.collectInMemory(dateRange, predicate);
  }

  /**
   * Generates the output filename based on date range and error status.
   *
   * Format: combined_logs_<startMillis>_<endMillis>[_HAD_ISSUES_COMBINING].<collectionDateUTC>.log
   *
   * @param dateRange Date range being collected
   * @param hasErrors Whether errors occurred during collection
   * @returns Generated filename (not full path)
   */
  private generateOutputFileName(
    dateRange: DateRangeUTC,
    hasErrors: boolean
  ): string {
    const collectionDate = new Date();
    const year = collectionDate.getUTCFullYear();
    const month = String(collectionDate.getUTCMonth() + 1).padStart(2, '0');
    const day = String(collectionDate.getUTCDate()).padStart(2, '0');
    const dateCollected = `${year}_${month}_${day}`;

    const baseName = `combined_logs_${dateRange.startMillis.millis}_${dateRange.endMillis.millis}`;
    const errorSuffix = hasErrors ? '_HAD_ISSUES_COMBINING' : '';

    return `${baseName}${errorSuffix}.${dateCollected}.log`;
  }
}
