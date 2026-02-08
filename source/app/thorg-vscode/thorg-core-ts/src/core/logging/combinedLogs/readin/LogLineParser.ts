import { EpochMillis } from '../data/EpochMillis';
import { AbsoluteFilePath } from '../../../file/path/AbsoluteFilePath';
import { ProcessingErrorType } from '../data/ProcessingResult';
import { ReadInLogLine, hasRequiredLogLineFields } from './data/ReadInLogLine';
import { ReadInVal, isValidReadInVal } from './data/ReadInVal';
import { Out, OutFactory, Val, ValType } from '@thorg/core-shared';

/**
 * Result of parsing a single log line.
 * Either success with typed log line, or error with details.
 */
export type ParseLineResult =
  | { success: true; logLine: ReadInLogLine }
  | {
      success: false;
      error: {
        errorType: ProcessingErrorType;
        message: string;
      };
    };

/**
 * Parses and validates single log lines from JSON format.
 *
 * Supports three log formats:
 * - Client logs: Include log_level field and user_specificity in values
 * - Server logs: No log_level field, no user_specificity in values
 * - Pre-init logs: Same as client logs
 *
 * Error Handling Strategy:
 * - Missing required fields (clazz, level, message, etc.) -> Fail entire line
 *   Rationale: Structural fields are essential; without them, the log entry is meaningless.
 * - Invalid values in values array -> Skip invalid value, continue parsing
 *   Rationale: Values are supplementary data; invalid values can be skipped while preserving the core log entry.
 *
 * Follows SRP - handles only line parsing, not file iteration or filtering.
 */
export class LogLineParser {
  private readonly out: Out;

  constructor(outFactory: OutFactory) {
    this.out = outFactory.getOutForClass('LogLineParser');
  }

  /**
   * Parses a single log line from JSON string.
   *
   * @param line - JSON string to parse
   * @param filePath - File path (for error reporting)
   * @param lineNumber - Line number (for error reporting)
   * @returns ParseLineResult with either typed log line or error
   */
  parseLine(line: string, filePath: AbsoluteFilePath, lineNumber: number): ParseLineResult {
    // Parse JSON
    let logEntry: unknown;
    try {
      logEntry = JSON.parse(line);
    } catch (error) {
      return {
        success: false,
        error: {
          errorType: ProcessingErrorType.JSON_PARSE_ERROR,
          message: error instanceof Error ? error.message : 'Invalid JSON',
        },
      };
    }

    // Validate required fields
    if (!hasRequiredLogLineFields(logEntry)) {
      return {
        success: false,
        error: {
          errorType: ProcessingErrorType.MISSING_TIMESTAMP, // Generic "missing field" error
          message: 'Log entry missing required fields (clazz, level, message, origin, sequenceNum, timestamp, or values)',
        },
      };
    }

    const entry = logEntry as Record<string, unknown>;

    // Parse timestamp
    const timestampStr = entry.timestamp as string;
    const timestamp = EpochMillis.parseIso8601(timestampStr);
    if (timestamp === undefined) {
      return {
        success: false,
        error: {
          errorType: ProcessingErrorType.INVALID_TIMESTAMP,
          message: `Invalid timestamp format: ${timestampStr}`,
        },
      };
    }

    // Parse values array (if present)
    let parsedValues: ReadInVal[] | undefined = undefined;

    if (entry.values !== undefined) {
      const valuesArray = entry.values as unknown[];
      const tempValues: ReadInVal[] = [];

      for (let i = 0; i < valuesArray.length; i++) {
        const valObj = valuesArray[i];

        if (!isValidReadInVal(valObj)) {
          // Skip invalid values but log warning
          // Don't fail entire line for one bad value (partial success model)
          this.out.warnNoWaiting(
            'Skipping invalid value in log entry',
            new Val(i, ValType.COUNT, 'value-index'),
            new Val(filePath.path, ValType.FILE_PATH, 'log-file'),
            new Val(lineNumber, ValType.LINE_NUMBER, 'line-number')
          );
          continue;
        }

        tempValues.push(valObj as ReadInVal);
      }

      parsedValues = tempValues;
    }

    // Build ReadInLogLine
    const logLine: ReadInLogLine = {
      timestamp,
      clazz: entry.clazz as string,
      level: entry.level as string,
      message: entry.message as string,
      origin: entry.origin as string,
      sequenceNum: entry.sequenceNum as number,
      ...(parsedValues !== undefined ? { values: Object.freeze(parsedValues) } : {}),
      // Optional: log_level (may be present in client, server, or pre-init logs)
      ...(typeof entry.log_level === 'string' ? { log_level: entry.log_level } : {}),
    };

    return {
      success: true,
      logLine,
    };
  }
}
