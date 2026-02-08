import { LogLevel } from '../data/LogLevel';
import { LogLevelProvider } from '../LogLevelProvider';
import { shouldLogAtLevel } from '../data/LogLevelUtil';

/**
 * LogLevelProvider that filters logs based on a configured minimum level.
 *
 * Only logs at or above the configured level will be processed.
 *
 * @example
 * const provider = new ConfigBasedLogLevelProvider(LogLevel.INFO);
 * provider.shouldWeLog(LogLevel.ERROR, 'MyClass'); // true
 * provider.shouldWeLog(LogLevel.DEBUG, 'MyClass'); // false
 */
export class ConfigBasedLogLevelProvider implements LogLevelProvider {
  /**
   * Create a new ConfigBasedLogLevelProvider.
   *
   * @param configuredLevel The minimum log level to allow.
   *   Logs below this level will be filtered out.
   */
  constructor(private readonly configuredLevel: LogLevel) {}

  /**
   * Determine if a log at the given level should be processed.
   *
   * @param logLevel The log level to check
   * @param className The class that is logging (not used for filtering, but required by interface)
   * @returns true if the log should be processed, false otherwise
   */
  shouldWeLog(logLevel: LogLevel, className: string): boolean {
    return shouldLogAtLevel(logLevel, this.configuredLevel);
  }

  /**
   * Get the configured minimum log level.
   *
   * @returns The configured log level
   */
  getConfiguredLevel(): LogLevel {
    return this.configuredLevel;
  }
}
