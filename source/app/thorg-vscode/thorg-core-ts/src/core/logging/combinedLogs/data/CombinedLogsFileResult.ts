import { AbsoluteFilePath } from '../../../file/path/AbsoluteFilePath';
import { ProcessingError } from './ProcessingResult';

/**
 * Result of a combined logs collection operation.
 *
 * Contains the path to the generated output file and statistics
 * about the collection process.
 *
 * @example
 * ```typescript
 * const result: CombinedLogsFileResult = {
 *   outputFilePath: new FilePath('/output/combined_logs_1234567890_1234567999.2025_11_15.log'),
 *   successCount: 1000,
 *   errorCount: 5,
 *   errors: [...]
 * };
 * ```
 */
export interface CombinedLogsFileResult {
  /** Path to the generated combined logs file */
  readonly outputFilePath: AbsoluteFilePath;
  /** Number of log entries successfully written */
  readonly successCount: number;
  /** Number of errors encountered (lines skipped + files failed) */
  readonly errorCount: number;
  /** Details of errors encountered during collection */
  readonly errors: ReadonlyArray<ProcessingError>;
}
