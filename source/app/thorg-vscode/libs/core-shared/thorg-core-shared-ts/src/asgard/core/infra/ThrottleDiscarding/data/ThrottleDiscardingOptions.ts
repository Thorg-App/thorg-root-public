/**
 * Configuration options for throttle discarding behavior.
 */
export interface ThrottleDiscardingOptions {
  /**
   * The minimum time interval (in milliseconds) between function executions.
   */
  readonly intervalMs: number;
}
