import { Out, OutFactory } from '../../logging/Out';
import { Val } from '../../logging/data/Val';
import { ValType } from '../../logging/data/ValType';
import { delay } from '../time/delay';
import { RetryConfig } from './RetryConfig';

/**
 * Executes async operations with retry logic using exponential backoff.
 *
 * Usage:
 * ```ts
 * const executor = new RetryExecutor(outFactory);
 * const result = await executor.execute(
 *   () => fetchData(),
 *   { maxAttempts: 3, initialDelayMs: 2000, operationName: 'fetchData' }
 * );
 * ```
 */
export class RetryExecutor {
  private readonly out: Out;

  constructor(outFactory: OutFactory) {
    this.out = outFactory.getOutForClass('RetryExecutor');
  }

  /**
   * Executes the provided async operation with retry logic.
   *
   * Uses exponential backoff: delay doubles after each failed attempt.
   * First retry waits initialDelayMs, second waits 2*initialDelayMs, etc.
   *
   * @param operation - The async operation to execute
   * @param config - Retry configuration
   * @returns The result of the successful operation
   * @throws The error from the last failed attempt if all retries are exhausted
   */
  async execute<T>(operation: () => Promise<T>, config: RetryConfig): Promise<T> {
    let lastError: Error | undefined;

    for (let attempt = 1; attempt <= config.maxAttempts; attempt++) {
      try {
        return await operation();
      } catch (error) {
        lastError = error instanceof Error ? error : new Error(String(error));

        const isLastAttempt = attempt === config.maxAttempts;

        if (isLastAttempt) {
          this.out.warnNoWaiting(
            'RetryExecutor_all_attempts_exhausted',
            new Val(config.operationName, ValType.RETRY_OPERATION_NAME, 'operation'),
            new Val(attempt, ValType.RETRY_ATTEMPT, 'final_attempt'),
            new Val(config.maxAttempts, ValType.RETRY_MAX_ATTEMPTS, 'max_attempts'),
            new Val(lastError, ValType.ERROR, 'final_error')
          );
        } else {
          const delayMs = this.calculateDelay(attempt, config.initialDelayMs);

          this.out.warnNoWaiting(
            'RetryExecutor_attempt_failed_will_retry',
            new Val(config.operationName, ValType.RETRY_OPERATION_NAME, 'operation'),
            new Val(attempt, ValType.RETRY_ATTEMPT, 'attempt'),
            new Val(config.maxAttempts, ValType.RETRY_MAX_ATTEMPTS, 'max_attempts'),
            new Val(delayMs, ValType.RETRY_DELAY_MS, 'delay_before_retry_ms'),
            new Val(lastError, ValType.ERROR, 'error')
          );

          await delay(delayMs);
        }
      }
    }

    // This should never happen due to the throw in the loop, but TypeScript needs it
    throw lastError!;
  }

  /**
   * Calculates the delay for the next retry using exponential backoff.
   *
   * Delay = initialDelayMs * 2^(attempt - 1)
   * - Attempt 1 fails -> wait initialDelayMs before attempt 2
   * - Attempt 2 fails -> wait 2*initialDelayMs before attempt 3
   * - Attempt 3 fails -> wait 4*initialDelayMs before attempt 4
   */
  private calculateDelay(failedAttempt: number, initialDelayMs: number): number {
    return initialDelayMs * Math.pow(2, failedAttempt - 1);
  }
}
