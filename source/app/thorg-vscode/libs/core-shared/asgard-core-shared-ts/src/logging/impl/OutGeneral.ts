import { Out } from '../Out';
import { LogSink } from '../LogSink';
import { LogLevelProvider } from '../LogLevelProvider';
import { Val, LogEntry, LogEntryFactory } from '../data';
import { LogLevel } from '../data/LogLevel';

/**
 * General-purpose Out implementation that routes logging calls to a LogSink.
 *
 * This is a simplified version compared to the Kotlin implementation:
 * - No OutConsumers support
 * - No backup logging
 * - Simplified error handling
 */
export class OutGeneral implements Out {
  private readonly className: string;
  private readonly logSink: LogSink;
  private readonly logLevelProvider: LogLevelProvider;
  private readonly logEntryFactory: LogEntryFactory;

  constructor(
    className: string,
    logSink: LogSink,
    logLevelProvider: LogLevelProvider,
    logEntryFactory: LogEntryFactory
  ) {
    this.className = className;
    this.logSink = logSink;
    this.logLevelProvider = logLevelProvider;
    this.logEntryFactory = logEntryFactory;
  }


  private shouldWeLog(logLevel: LogLevel): boolean {
    return this.logLevelProvider.shouldWeLog(logLevel, this.className);
  }

  async log(logLevel: LogLevel, message: string, ...values: Val[]): Promise<void> {
    if (!this.shouldWeLog(logLevel)) {
      return;
    }

    const logEntry: LogEntry = this.logEntryFactory.createLogEntry({
      logLevel,
      className: this.className,
      message,
      values,
    });

    try {
      await this.logSink.logImpl(logEntry);
    } catch (error) {
      // Fallback: log to console if sink fails
      console.error('LogSink failed to process log entry:', error);
      console.error('Original log entry:', logEntry);
    }
  }

  async error(message: string, ...values: Val[]): Promise<void> {
    await this.log(LogLevel.ERROR, message, ...values);
  }

  async warn(message: string, ...values: Val[]): Promise<void> {
    await this.log(LogLevel.WARN, message, ...values);
  }

  async dataError(message: string, ...values: Val[]): Promise<void> {
    await this.log(LogLevel.DATA_ERROR, message, ...values);
  }

  async infoHighlight(message: string, ...values: Val[]): Promise<void> {
    await this.log(LogLevel.INFO_HIGHLIGHT, message, ...values);
  }



  async info(message: string, ...values: Val[]): Promise<void> {
    await this.log(LogLevel.INFO, message, ...values);
  }

  async debug(message: string, ...values: Val[]): Promise<void> {
    await this.log(LogLevel.DEBUG, message, ...values);
  }

  warnNoWaiting(message: string, ...values: Val[]): void {
    this.warn(message, ...values);
  }

  dataErrorNoWaiting(message: string, ...values: Val[]): void {
    this.dataError(message, ...values);
  }

  infoHighlightNoWaiting(message: string, ...values: Val[]): void {
    this.infoHighlight(message, ...values);
  }

  infoNoWaiting(message: string, ...values: Val[]): void {
    this.info(message, ...values);
  }

  debugNoWaiting(message: string, ...values: Val[]): void {
    this.debug(message, ...values);
  }

  errorNoWaiting(message: string, ...values: Val[]): void {
    this.error(message, ...values);
  }
}
