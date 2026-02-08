/**
 * Configuration for retry behavior.
 */
export interface RetryConfig {
  /**
   * Maximum number of attempts (including the initial attempt).
   * For example, maxAttempts=3 means: 1 initial + up to 2 retries.
   */
  readonly maxAttempts: number;

  /**
   * Initial delay in milliseconds before the first retry.
   * Subsequent retries will use exponential backoff based on this value.
   */
  readonly initialDelayMs: number;

  /**
   * Human-readable name of the operation being retried.
   * Used for logging purposes.
   */
  readonly operationName: string;
}

/**
 * Factory for creating common retry configurations.
 */
export class RetryConfigFactory {
  /**
   * Default retry configuration with exponential backoff.
   * - 3 attempts (1 initial + 2 retries)
   * - 2 second initial delay
   */
  static defaultConfig(operationName: string): RetryConfig {
    return {
      maxAttempts: 3,
      initialDelayMs: 2000,
      operationName,
    };
  }

  /**
   * Light retry configuration for heavier operations.
   * - 2 attempts (1 initial + 1 retry)
   * - 2 second initial delay
   */
  static lightConfig(operationName: string): RetryConfig {
    return {
      maxAttempts: 2,
      initialDelayMs: 2000,
      operationName,
    };
  }
}
