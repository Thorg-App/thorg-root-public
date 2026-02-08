import { AbsoluteFilePath } from '../../../../file/path/AbsoluteFilePath';
import { ProcessingErrorType } from '../../data/ProcessingResult';
import { ReadInLogLine } from './ReadInLogLine';
import { DateRangeUTC } from '../../data/DateRangeUTC';

/**
 * Result of collecting logs into memory.
 *
 * ⚠️ MEMORY WARNING: All matching logs are loaded into memory.
 * Best for recent/focused date ranges (hours to days).
 * Large date ranges (weeks/months) may consume significant memory.
 *
 * Follows partial success model - processing continues on errors,
 * collecting both successful lines and error information.
 */
export interface CollectInMemoryResult {
  /**
   * Successfully parsed and filtered log lines.
   * Sorted by timestamp in ascending order.
   */
  readonly lines: ReadonlyArray<ReadInLogLine>;

  /**
   * Errors encountered during collection.
   * Non-critical errors - processing continues after encountering them.
   */
  readonly errors: ReadonlyArray<CollectionError>;

  /**
   * Date range filter that was applied during log collection.
   * This represents the time window that was searched, not necessarily
   * the range of timestamps in the actual log lines returned.
   */
  readonly dateRange: DateRangeUTC;
}

/**
 * Structured error information for log collection.
 * Similar to ProcessingError but tailored for in-memory collection.
 */
export interface CollectionError {
  /** The log file where the error occurred */
  readonly filePath: AbsoluteFilePath;

  /** Line number where the error occurred (undefined for file-level errors) */
  readonly lineNumber: number | undefined;

  /** Type of error encountered (reuses existing enum) */
  readonly errorType: ProcessingErrorType;

  /** Human-readable error message */
  readonly message: string;
}
