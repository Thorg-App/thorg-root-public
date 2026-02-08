import { AbsoluteFilePath } from '../../../file/path/AbsoluteFilePath';

/**
 * Types of errors that can occur during log file processing.
 */
export enum ProcessingErrorType {
  /** Failed to read the log file */
  FILE_READ_ERROR = 'file-read-error',
  /** Failed to parse a line as JSON */
  JSON_PARSE_ERROR = 'json-parse-error',
  /** Log entry is missing the timestamp field */
  MISSING_TIMESTAMP = 'missing-timestamp',
  /** Timestamp format is invalid or cannot be parsed */
  INVALID_TIMESTAMP = 'invalid-timestamp',
}

/**
 * Represents a non-critical error encountered during log processing.
 * Processing continues after these errors are encountered.
 */
export interface ProcessingError {
  /** The log file where the error occurred */
  readonly filePath: AbsoluteFilePath;
  /** Line number where the error occurred (undefined for file-level errors) */
  readonly lineNumber: number | undefined;
  /** Type of error encountered */
  readonly errorType: ProcessingErrorType;
  /** Human-readable error message */
  readonly message: string;
}

/**
 * Result of processing log files.
 * Contains success counts and details of any errors encountered.
 */
export interface ProcessingResult {
  /** Number of log entries successfully written to output */
  readonly entriesWritten: number;
  /** Number of files successfully processed (fully or partially) */
  readonly filesProcessed: number;
  /** Number of files that completely failed to process */
  readonly filesFailed: number;
  /** Number of lines that were skipped due to errors */
  readonly linesSkipped: number;
  /** Non-critical errors encountered during processing */
  readonly errors: ReadonlyArray<ProcessingError>;
}
