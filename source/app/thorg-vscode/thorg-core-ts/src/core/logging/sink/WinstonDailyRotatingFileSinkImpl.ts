import {
  ClientLogOrigin,
  Disposable,
  LogEntry,
  LogEntryFactory,
  LogEntryUtil,
  LogLevel,
  LogSink,
  NoThrowLogSinkDecorator,
  Val,
  ValError,
  ValType,
} from '@thorg/core-shared';
import winston from 'winston';
import DailyRotateFile from 'winston-daily-rotate-file';
import { IDirectory } from '../../file/directory/Directory';
import { PlatformDetector } from '../../util/platform/PlatformDetector';
import { WinstonLoggerFactory } from './WinstonLoggerFactory';
import { LogFileBaseName } from './LogFileBaseName';

/**
 * LogSink that writes to daily rotating log files using Winston.
 *
 * Log files are created in the format: <name>.<date>.log
 * For example: app.2025_10_14.log
 *
 * Features:
 * - Automatic daily rotation at midnight UTC (not local timezone, for simplicity)
 * - Date format uses underscores: basename.YYYY_MM_DD.log (close to Pino format)
 * - Size-based rotation (default: 20MB max per file, configurable)
 * - Automatic cleanup of logs older than retention period (default: 30 days)
 * - JSON format with ISO 8601 timestamps
 * - Backup sink fallback for error resilience
 *
 * Size-Based Rotation Behavior:
 * When a log file exceeds the maxSize limit, Winston automatically:
 * 1. Closes the current log file
 * 2. Renames it with an incremented counter suffix (e.g., app.2025_10_14.log → app.2025_10_14.log.1)
 * 3. Creates a new file with the original name (e.g., app.2025_10_14.log)
 * 4. Continues writing to the new file
 * 5. All log entries are preserved during rotation (no data loss)
 *
 * Example file sequence after size-based rotation:
 * - app.2025_10_14.log      (current active file)
 * - app.2025_10_14.log.1    (first rotated file, 20MB)
 * - app.2025_10_14.log.2    (second rotated file, 20MB)
 *
 * The rotation is atomic and happens synchronously during the write operation,
 * ensuring no log entries are lost. The library buffers writes and flushes
 * periodically or on file rotation.
 *
 * Use {@link WinstonDailyRotatingFileSinkFactory.create} to instantiate this class.
 */
export interface WinstonDailyRotatingFileSink extends LogSink, Disposable {}

/**
 * Factory for creating WinstonDailyRotatingFileSink instances with validation.
 * Separates creation/validation concerns from the sink's logging responsibilities.
 */
export class WinstonDailyRotatingFileSinkFactory {
  /**
   * Creates a new WinstonDailyRotatingFileSink with validation.
   *
   * @param logDirectory - Directory where log files will be stored
   * @param logFileBaseName - Base name for log files (e.g., 'app' results in 'app.2025_10_14.log')
   * @param backupSink - Fallback sink for when Winston logging fails
   * @param logEntryFactory - Factory for creating log entries
   * @returns Promise that resolves to a configured WinstonDailyRotatingFileSink
   * @throws {Error} If logDirectory or logFileBaseName is invalid
   */
  static async create(
    logDirectory: IDirectory,
    logFileBaseName: LogFileBaseName,
    backupSink: LogSink,
    logEntryFactory: LogEntryFactory
  ): Promise<WinstonDailyRotatingFileSink> {
    // Validate parameters
    if (!logDirectory) {
      throw new Error('logDirectory is required and cannot be null or undefined');
    }
    if (!logFileBaseName || typeof logFileBaseName !== 'string' || logFileBaseName.trim().length === 0) {
      throw new Error('logFileBaseName must be a non-empty string');
    }

    // Validate logFileBaseName doesn't contain the platform's path separator
    const pathSeparator = PlatformDetector.FILE_SEPARATOR;
    if (logFileBaseName.includes(pathSeparator)) {
      throw new Error(`logFileBaseName cannot contain path separator [${pathSeparator}]`);
    }

    // Ensure directory exists before creating logger
    await logDirectory.mkdirs();

    // Create logger and transport BEFORE constructing sink
    // This allows the constructor to remain synchronous
    const logFilePath = logDirectory.resolve(logFileBaseName).path;
    const { logger, transport } = await WinstonLoggerFactory.createDailyRotatingFileLogger(logFilePath);

    return new WinstonDailyRotatingFileSinkImpl(
      logger,
      transport,
      NoThrowLogSinkDecorator.wrap(backupSink),
      logEntryFactory
    );
  }
}

class WinstonDailyRotatingFileSinkImpl implements WinstonDailyRotatingFileSink {
  private readonly logger: winston.Logger;
  private readonly transport: DailyRotateFile;
  private isDisposed = false;

  /**
   * Creates a new WinstonDailyRotatingFileSink.
   * Use WinstonDailyRotatingFileSinkFactory.create() for validated instance creation.
   *
   * @param logger - Winston logger instance (pre-created by factory)
   * @param transport - Winston DailyRotateFile transport (pre-created by factory)
   * @param backupSink - Backup log sink to write when Winston fails
   * @param logEntryFactory - Factory for creating log entries
   */
  constructor(
    logger: winston.Logger,
    transport: DailyRotateFile,
    private readonly backupSink: NoThrowLogSinkDecorator,
    private readonly logEntryFactory: LogEntryFactory
  ) {
    // Store pre-created logger and transport
    this.logger = logger;
    this.transport = transport;

    // Set up error handling for transport failures
    this.transport.on('error', (error: Error) => {
      // Winston transport error - log to backup sink
      // Note: Fire-and-forget pattern (cannot await in event handler)
      // backupSink is wrapped with NoThrowLogSinkDecorator so it never throws
      void this.backupSink.logImpl(
        this.logEntryFactory.createLogEntry({
          logLevel: LogLevel.ERROR,
          className: 'WinstonDailyRotatingFileSinkImpl',
          message: 'Winston transport error',
          values: [new ValError(error, 'transport-error')],
        })
      );
    });
  }

  /**
   * [WinstonDailyRotatingFileSink simplified-log-levels](thorg://notes/5lhs4xl5dv122k3qsud89oq)
   * @AnchorPoint("anchor_point.WgnPlHeZ77U0jqyGkIKbCumt.E") */
  async logImpl(logEntry: LogEntry): Promise<void> {
    if (this.isDisposed) {
      // Sink is disposed, fall back to backup sink to avoid losing the log
      await this.backupSink.logImpl(logEntry);
      return;
    }

    try {
      // Extract message and logLevel, pass everything else as metadata
      const { message, logLevel, ...metaData } = logEntry;

      // Add log_level back to metadata for structured logging, so that we retain
      // the original log level in the JSON output even though we have to simplify
      // to align with Winston levels.
      const enrichedMetaData = { ...metaData, log_level: logLevel };

      // Map Thorg log levels to Winston log levels
      // NOTE: No default case to ensure compile-time exhaustiveness checking
      switch (logLevel) {
        case LogLevel.ERROR:
          this.logger.error(message, enrichedMetaData);
          return;
        case LogLevel.WARN:
          this.logger.warn(message, enrichedMetaData);
          return;
        case LogLevel.DATA_ERROR:
          this.logger.info(message, enrichedMetaData);
          return;
        case LogLevel.INFO_HIGHLIGHT:
          this.logger.info(message, enrichedMetaData);
          return;
        case LogLevel.INFO:
          this.logger.info(message, enrichedMetaData);
          return;
        case LogLevel.DEBUG:
          this.logger.debug(message, enrichedMetaData);
          return;
        case LogLevel.TRACE:
          this.logger.silly(message, enrichedMetaData);
          return;
      }

      // Exhaustiveness check: if a new LogLevel is added and not handled above,
      // TypeScript will show a compile error on the line below
      const _exhaustiveCheck: never = logLevel;
    } catch (error) {
      // Last resort fallback - logging system itself has failed
      // Don't rethrow - logging failures shouldn't crash the application
      await this.backupSink.logImpl(
        this.logEntryFactory.createLogEntry({
          logLevel: LogLevel.ERROR,
          className: 'WinstonDailyRotatingFileSinkImpl',
          message: 'Winston failed to log',
          values: [
            new ValError(error, 'error-when-logging'),
            new Val(LogEntryUtil.safeEntryJson(logEntry), ValType.LOG_ENTRY, 'log-entry-that-failed-to-log'),
          ],
        })
      );
    }
  }

  /**
   * Dispose of the logger and flush any pending logs.
   * Should be called when shutting down to ensure all logs are written.
   * After disposal, calling logImpl will route logs to backup sink.
   *
   * This method follows "best effort" shutdown semantics:
   * - Errors during disposal are logged to backup sink but not rethrown
   * - The sink is marked as disposed regardless of errors
   * - Multiple calls to dispose() are safe (idempotent)
   *
   * @returns Promise that resolves when disposal is complete (or best effort attempted)
   */
  async dispose(): Promise<void> {
    if (this.isDisposed) {
      return;
    }

    // Mark as disposed immediately to prevent re-entry and race conditions.
    // Trade-off: If disposal fails below, the sink remains marked as disposed
    // and won't retry. This is acceptable because:
    // 1. Prevents concurrent disposal attempts (thread safety)
    // 2. Disposal is "best effort" - errors are logged but not rethrown
    // 3. Retrying disposal after failure could worsen the situation
    this.isDisposed = true;

    try {
      // Winston's close() method automatically flushes all transports
      // and closes file handles. This is simpler than Pino's flush+flushSync+end.
      // Close is synchronous, so we just call it and give it a moment to flush
      this.logger.close();

      // Wait a brief moment for final flush
      await new Promise((resolve) => setTimeout(resolve, 100));
    } catch (error) {
      // Log disposal error but don't throw - we're shutting down anyway
      await this.backupSink.logImpl(
        this.logEntryFactory.createLogEntry({
          logLevel: LogLevel.ERROR,
          className: 'WinstonDailyRotatingFileSinkImpl',
          message: `Logger disposal error: ${error instanceof Error ? error.message : String(error)}`,
          values: [new ValError(error, 'disposal-error')],
        })
      );
    }
  }
}
