import { Val } from './Val';
import { ValSerialized } from './ValSerialized';
import { LogLevel } from './LogLevel';

export class LogEntryUtil {
  static safeEntryJson(logEntry: LogEntry) {
    try {
      return JSON.stringify(logEntry);
    } catch (e: unknown) {
      return 'FAILED_TO_STRINGIFY_LOG_ENTRY';
    }
  }
}

/**
 * A structured log entry containing all information about a single log event.
 *
 * Use {@link LogEntryFactory} to create instances of this interface.
 *
 * Also see {@link LogEntryUtil} for utility methods for this interface.
 *
 * @AnchorPoint("anchor_point.GuYod4n59FkOmqXxxEB6oalr.E")
 */
export interface LogEntry {
  /** Monotonically increasing sequence number within a single process. */
  sequenceNum: number;

  /**
   * Identifies the process/area where the log entry was created (e.g., 'vsc_main', 'dev_bootstrap').
   *
   * @AnchorPoint("anchor_point.0X0tfqnwMTygiSQdmFhEAiQu.E")
   */
  origin: string;

  /** ISO 8601 timestamp of when the log entry was created. */
  timestamp: string;
  logLevel: LogLevel;
  clazz: string;
  message: string;
  values: ValSerialized[];
}

/**
 * Parameters for creating a LogEntry.
 */
export interface CreateLogEntryParams {
  logLevel: LogLevel;
  className: string;
  message: string;
  values: Val[];
}
