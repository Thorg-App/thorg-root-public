import { AbsoluteFilePath } from '../../file/path/AbsoluteFilePath';
import { Directory } from '../../file/directory/Directory';
import { Out, OutFactory, Val, ValError, ValType } from '@thorg/core-shared';
import { DateRangeUTC, EpochMillis } from './data/DateRangeUTC';
import {
  ProcessingResult,
  ProcessingError,
  ProcessingErrorType,
} from './data/ProcessingResult';
import { AsgardFile } from '../../file/file/AsgardFile';
import { createReadStream } from 'fs';
import * as readline from 'readline';
import { LogLineParser } from './readin/LogLineParser';

/**
 * Internal type for building up processing results.
 */
interface ProcessingResultBuilder {
  entriesWritten: number;
  filesProcessed: number;
  filesFailed: number;
  linesSkipped: number;
  errors: ProcessingError[];
}

/**
 * Internal type for single file processing result.
 */
interface FileProcessingResult {
  entriesWritten: number;
  linesSkipped: number;
  errors: ProcessingError[];
}

/**
 * Internal type for single line processing result.
 */
interface LineProcessingResult {
  written: boolean;
  error?: ProcessingError;
}

/**
 * Processes log files by filtering entries within a timestamp range
 * and combining them into a single output file.
 *
 * Strategy:
 * - Reads files line-by-line (no full file loading)
 * - Filters by ISO8601 timestamp in each log entry
 * - Writes to output file incrementally
 * - Partial success: continues on individual line errors
 *
 * Does NOT sort entries - combines in file order.
 */
export class LogFileProcessor {
  private readonly out: Out;
  private readonly logLineParser: LogLineParser;

  constructor(outFactory: OutFactory) {
    this.out = outFactory.getOutForClass('LogFileProcessor');
    this.logLineParser = new LogLineParser(outFactory);
  }

  /**
   * Processes and combines log files into a single output file.
   *
   * @param logFilePaths Files to process (in order)
   * @param dateRange UTC timestamp range for filtering (inclusive)
   * @param outputFilePath Where to write combined logs
   * @returns Result with success/error counts
   * @throws CombinedLogsError if output file cannot be created/written
   */
  async processAndCombine(
    logFilePaths: ReadonlyArray<AbsoluteFilePath>,
    dateRange: DateRangeUTC,
    outputFilePath: AbsoluteFilePath
  ): Promise<ProcessingResult> {
    await this.initializeOutputFile(outputFilePath);

    const result: ProcessingResultBuilder = {
      entriesWritten: 0,
      filesProcessed: 0,
      filesFailed: 0,
      linesSkipped: 0,
      errors: [],
    };

    for (const logFilePath of logFilePaths) {
      try {
        const fileResult = await this.processFile(
          logFilePath,
          dateRange,
          outputFilePath
        );

        result.entriesWritten += fileResult.entriesWritten;
        result.filesProcessed += 1;
        result.linesSkipped += fileResult.linesSkipped;
        result.errors.push(...fileResult.errors);
      } catch (error) {
        // File-level error - log and continue with next file
        result.filesFailed += 1;
        result.errors.push({
          filePath: logFilePath,
          lineNumber: undefined,
          errorType: ProcessingErrorType.FILE_READ_ERROR,
          message: error instanceof Error ? error.message : String(error),
        });

        this.out.errorNoWaiting(
          'Failed to process log file',
          new Val(logFilePath.path, ValType.FILE_PATH, 'log-file'),
          new ValError(error, 'file-error')
        );
      }
    }

    // After all files processed, append error summary if errors exist
    if (result.errors.length > 0 || result.filesFailed > 0) {
      await this.appendErrorSummary(outputFilePath, result);
    }

    this.out.infoNoWaiting(
      'Completed log processing',
      new Val(result.entriesWritten, ValType.COUNT, 'entries-written'),
      new Val(result.filesProcessed, ValType.COUNT, 'files-processed'),
      new Val(result.filesFailed, ValType.COUNT, 'files-failed'),
      new Val(result.linesSkipped, ValType.COUNT, 'lines-skipped')
    );

    return Object.freeze({
      ...result,
      errors: Object.freeze(result.errors),
    }) as ProcessingResult;
  }

  /**
   * Initializes the output file by ensuring parent directory exists
   * and creating an empty file (overwrites if exists).
   */
  private async initializeOutputFile(outputFilePath: AbsoluteFilePath): Promise<void> {
    const parentPath = outputFilePath.parent();
    if (parentPath === null) {
      throw new Error("output file path should not be at root.")
    }
    const parentDir = new Directory(parentPath);
    await parentDir.mkdirs();

    const outputFile = new AsgardFile(outputFilePath);
    await outputFile.writeText(''); // Initialize as empty
  }

  /**
   * Processes a single log file line-by-line.
   */
  private async processFile(
    logFilePath: AbsoluteFilePath,
    dateRange: DateRangeUTC,
    outputFilePath: AbsoluteFilePath
  ): Promise<FileProcessingResult> {
    const result: FileProcessingResult = {
      entriesWritten: 0,
      linesSkipped: 0,
      errors: [],
    };

    const fileStream = createReadStream(logFilePath.path, {
      encoding: 'utf-8',
    });

    const rl = readline.createInterface({
      input: fileStream,
      crlfDelay: Infinity, // Handle both \n and \r\n
    });

    let lineNumber = 0;
    const outputFile = new AsgardFile(outputFilePath);

    for await (const line of rl) {
      lineNumber++;

      if (!line.trim()) {
        continue; // Skip empty lines
      }

      const processResult = await this.processLine(
        line,
        lineNumber,
        logFilePath,
        dateRange,
        outputFile
      );

      if (processResult.written) {
        result.entriesWritten++;
      } else if (processResult.error) {
        result.linesSkipped++;
        result.errors.push(processResult.error);
      }
      // else: filtered out by timestamp (not counted as error)
    }

    return result;
  }

  /**
   * Processes a single line from a log file.
   */
  private async processLine(
    line: string,
    lineNumber: number,
    logFilePath: AbsoluteFilePath,
    dateRange: DateRangeUTC,
    outputFile: AsgardFile
  ): Promise<LineProcessingResult> {
    // Use LogLineParser to parse and validate
    const parseResult = this.logLineParser.parseLine(line, logFilePath, lineNumber);

    if (!parseResult.success) {
      return {
        written: false,
        error: {
          filePath: logFilePath,
          lineNumber,
          errorType: parseResult.error.errorType,
          message: parseResult.error.message,
        },
      };
    }

    const logLine = parseResult.logLine;

    // Filter by date range (inclusive)
    if (!logLine.timestamp.isWithinRange(dateRange.startMillis, dateRange.endMillis)) {
      return { written: false }; // Filtered out (not an error)
    }

    // Write original line to output file (preserve original format)
    await outputFile.appendLine(line);
    return { written: true };
  }

  /**
   * Appends error summary JSON to the output file if errors occurred.
   */
  private async appendErrorSummary(
    outputFilePath: AbsoluteFilePath,
    result: ProcessingResultBuilder
  ): Promise<void> {
    try {
      const errorSummary = {
        errorSummary: {
          totalErrors: result.errors.length,
          filesProcessed: result.filesProcessed,
          filesFailed: result.filesFailed,
          linesSkipped: result.linesSkipped,
          errors: result.errors.map((e) => ({
            file: e.filePath.path,
            line: e.lineNumber,
            type: e.errorType,
            message: e.message,
          })),
        },
      };

      const outputFile = new AsgardFile(outputFilePath);
      await outputFile.appendLine(''); // Empty line separator
      await outputFile.appendLine(JSON.stringify(errorSummary));

      this.out.infoNoWaiting(
        'Appended error summary to output file',
        new Val(result.errors.length, ValType.COUNT, 'error-count')
      );
    } catch (error) {
      // Log warning but don't throw - output file already has valid log data
      this.out.warnNoWaiting(
        'Failed to append error summary',
        new ValError(error, 'append-error')
      );
    }
  }
}
