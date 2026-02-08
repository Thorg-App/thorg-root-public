import { LogEntry } from './data/LogEntry';
import { LogSink } from './LogSink';

/**
 * LogSink implementation that writes to console.
 * This is ok during development, but more robust logging solutions
 * should be used in production.
 */
export class ConsoleLogSink implements LogSink {
  async logImpl(logEntry: LogEntry): Promise<void> {
    console.log('[' + logEntry.origin + ']: ' + JSON.stringify(logEntry));
  }
}
