import { LogEntry } from './data';

/**
 * Interface for handling log output.
 * Implementations define how logs are written (e.g., to console, file, remote service).
 */
export interface LogSink {
  /**
   * Write a single log entry.
   */
  logImpl(logEntry: LogEntry): Promise<void>;
}
