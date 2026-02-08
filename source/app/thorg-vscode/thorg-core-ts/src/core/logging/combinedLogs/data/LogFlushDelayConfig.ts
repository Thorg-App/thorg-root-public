/**
 * Configuration for log flush delays in CombinedLogsCollector.
 *
 * With `highWaterMark: 0` in WinstonLoggerFactory, logs flush to OS immediately.
 * Integration tests prove logs are readable within 50ms.
 *
 * See APs from [LogFlushDelayConfig](thorg://notes/nif4buiz1472kakvnzixony) to find
 * the related integration tests.
 *
 * @AnchorPoint("anchor_point.9Bav5vnh6rjAHYJgG03uy4v7.E")
 */
export interface LogFlushDelayConfig {
  /**
   * Delay in milliseconds before collecting logs to file.
   * Production: 50ms (proven by integration tests)
   * Tests: 0ms
   */
  readonly collectDelayMillis: number;

  /**
   * Delay in milliseconds before collecting logs into memory.
   * Production: 50ms (proven by integration tests)
   * Tests: 0ms
   */
  readonly collectInMemoryDelayMillis: number;
}

/**
 * Production configuration with minimal proven delays.
 * 
 * See APs from [LogFlushDelayConfig](thorg://notes/nif4buiz1472kakvnzixony)
 * for integration test references.
 */
export const PRODUCTION_LOG_FLUSH_DELAY_CONFIG: LogFlushDelayConfig = {
  collectDelayMillis: 1000,
  collectInMemoryDelayMillis: 1000,
};

/**
 * Test configuration with zero delays for fast tests.
 */
export const TEST_LOG_FLUSH_DELAY_CONFIG: LogFlushDelayConfig = {
  collectDelayMillis: 0,
  collectInMemoryDelayMillis: 0,
};
