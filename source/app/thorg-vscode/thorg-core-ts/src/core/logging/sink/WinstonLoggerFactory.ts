import winston from 'winston';
import DailyRotateFile from 'winston-daily-rotate-file';
import { promises as fs } from 'fs';
import path from 'path';

/**
 * Result of creating a Winston logger with DailyRotateFile transport.
 */
export interface WinstonLoggerWithTransport {
  logger: winston.Logger;
  transport: DailyRotateFile;
}

/**
 * Options for configuring Winston logger.
 */
export interface WinstonLoggerOptions {
  /**
   * Maximum size of log file before rotation.
   * Can be a number of bytes, or units of kb, mb, gb.
   * Examples: '20m', '100mb', '1g', 1048576 (bytes)
   * Default: '20m' (20 megabytes)
   */
  maxSize?: string | number;

  /**
   * Maximum number of logs to keep or duration.
   * Examples: '30d' (30 days), '10' (10 files), 10 (10 files)
   * Default: '30d' (30 days)
   */
  maxFiles?: string | number;

  /**
   * Winston log level.
   * Default: 'silly' (most verbose, includes all levels)
   */
  level?: string;
}

/**
 * Factory for creating Winston loggers with daily rotating file transport.
 * Separates logger creation concerns from logging implementation,
 * making it easier to test logger configuration independently.
 */
export class WinstonLoggerFactory {
  /**
   * Creates a Winston logger with daily rotating file transport.
   *
   * Configuration:
   * - Rotates daily at midnight UTC (not local timezone, for simplicity)
   * - Date format: YYYY_MM_DD (e.g., app.2025_10_14.log)
   * - Size-based rotation: Configurable max per file (default: 20MB)
   * - Retention: Configurable days of logs (default: 30 days)
   * - Format: JSON with ISO 8601 timestamps
   * - Auto-creates log directory if it doesn't exist
   *
   * @param logFilePath - Full path including base name (e.g., /path/to/logs/app)
   *                      Winston will append date pattern: app.2025_10_14.log
   * @param options - Optional configuration for logger behavior
   * @returns Promise that resolves to object containing logger and transport
   */
  static async createDailyRotatingFileLogger(
    logFilePath: string,
    options?: WinstonLoggerOptions
  ): Promise<WinstonLoggerWithTransport> {
    const {
      maxSize = '20m',
      maxFiles = '30d',
      level = 'silly',
    } = options ?? {};
    // Create log directory if it doesn't exist (Winston doesn't auto-create)
    const logDirectory = path.dirname(logFilePath);
    await fs.mkdir(logDirectory, { recursive: true });

    // Extract base filename (without directory)
    const baseFilename = path.basename(logFilePath);

    // Configure DailyRotateFile transport
    const transport = new DailyRotateFile({
      dirname: logDirectory,
      filename: `${baseFilename}.%DATE%.log`, // e.g., app.%DATE%.log → app.2025_10_14.log
      datePattern: 'YYYY_MM_DD', // Use underscores (close to Pino format)
      utc: true, // Use UTC for rotation (simpler than local timezone)
      maxSize, // Rotate if file exceeds this size
      maxFiles, // Keep this many days/files of logs
      zippedArchive: false, // Don't compress (can enable later if needed)

      // Disable buffering to ensure immediate writes to OS
      // Setting highWaterMark to 0 forces each write to go directly to the file system
      // without waiting for buffer to fill. This ensures logs are available for reading
      // with minimal delay (subject only to OS buffering).
      // flags: 'a' - Append mode (don't truncate existing files on restart)
      options: { highWaterMark: 0, flags: 'a' },

      // Format configuration
      format: winston.format.combine(
        winston.format.timestamp({
          format: () => new Date().toISOString(), // ISO 8601 UTC: 2025-10-14T10:30:45.123Z
        }),
        winston.format.json() // JSON output
      ),
    });

    // Create Winston logger with npm levels (error, warn, info, http, verbose, debug, silly)
    const logger = winston.createLogger({
      level,
      levels: winston.config.npm.levels, // Use standard npm levels
      transports: [transport],
    });

    return { logger, transport };
  }
}
