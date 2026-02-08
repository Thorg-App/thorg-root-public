import { LogLevelProvider } from '../LogLevelProvider';
import { LogLevel } from '../data/LogLevel';

/**
 * Simple LogLevelProvider that allows all log levels.
 * This is useful for development and basic logging scenarios.
 */
export class AllowAllLogLevelProvider implements LogLevelProvider {
  shouldWeLog(logLevel: LogLevel, className: string): boolean {
    return true;
  }

  static instance() {
    return new AllowAllLogLevelProvider();
  }
}
