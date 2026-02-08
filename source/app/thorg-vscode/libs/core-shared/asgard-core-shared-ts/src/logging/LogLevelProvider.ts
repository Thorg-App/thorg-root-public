import { LogLevel } from './data/LogLevel';

/**
 * Provides log level filtering decisions.
 * Determines whether a log at a given level should be processed.
 */
export interface LogLevelProvider {
  /**
   * Determine if a log at the given level should be processed for the specified class.
   *
   * @param logLevel The log level to check
   * @param className The class that is logging
   * @returns true if the log should be processed, false otherwise
   */
  shouldWeLog(logLevel: LogLevel, className: string): boolean;
}
