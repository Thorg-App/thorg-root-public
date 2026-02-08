import { LogLevel } from '@thorg/core-shared';

/**
 * Advanced configuration data for Thorg.
 *
 * Contains advanced settings that control server behavior.
 */
export interface AdvancedConfigData {
  /**
   * Minimum log level for server output.
   *
   * Default: INFO
   */
  readonly logLevel: LogLevel;
}
