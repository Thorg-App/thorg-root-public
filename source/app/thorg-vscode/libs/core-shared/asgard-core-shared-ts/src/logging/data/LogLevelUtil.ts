import { LogLevel } from './LogLevel';

/**
 * Ordered array of log levels from least to most severe.
 *
 * Order matches Kotlin LogLevel numeric values for the subset of levels used in TypeScript client:
 * - TRACE (5)
 * - DEBUG (10)
 * - INFO (20)
 * - INFO_HIGHLIGHT (22)
 * - DATA_ERROR (25)
 * - WARN (30)
 * - ERROR (40)
 *
 * Note: Kotlin has additional levels (INFO_CHATTER, INFO_VERBOSE, FATAL)
 * that are not implemented in TypeScript client logging.
 *
 * Reference: /source/libraries/kotlin-mp/asgardCore/src/commonMain/kotlin/com/asgard/core/out/LogLevel.kt
 */
const LOG_LEVEL_ORDER: readonly LogLevel[] = [
  LogLevel.TRACE,
  LogLevel.DEBUG,
  LogLevel.INFO,
  LogLevel.INFO_HIGHLIGHT,
  LogLevel.DATA_ERROR,
  LogLevel.WARN,
  LogLevel.ERROR,
] as const;

/**
 * Get the severity index of a log level.
 * Higher index = more severe.
 *
 * @param level The log level
 * @returns Severity index (0-6), or -1 if level is not recognized
 */
export function getLogLevelSeverity(level: LogLevel): number {
  return LOG_LEVEL_ORDER.indexOf(level);
}

/**
 * Determine if a message at messageLevel should be logged given the configured level.
 *
 * @param messageLevel The level of the log message
 * @param configuredLevel The minimum configured log level
 * @returns true if messageLevel is at least as severe as configuredLevel
 *
 * @example
 * shouldLogAtLevel(LogLevel.ERROR, LogLevel.INFO) // true (ERROR >= INFO)
 * shouldLogAtLevel(LogLevel.DEBUG, LogLevel.INFO) // false (DEBUG < INFO)
 * shouldLogAtLevel(LogLevel.INFO, LogLevel.INFO) // true (INFO >= INFO)
 */
export function shouldLogAtLevel(
  messageLevel: LogLevel,
  configuredLevel: LogLevel
): boolean {
  const messageSeverity = getLogLevelSeverity(messageLevel);
  const configuredSeverity = getLogLevelSeverity(configuredLevel);

  // If either level is unrecognized, log it (fail-safe)
  if (messageSeverity === -1 || configuredSeverity === -1) {
    return true;
  }

  return messageSeverity >= configuredSeverity;
}
