import { ProcessAsserter } from './ProcessAsserter';

/**
 * Main asserter class that provides access to various assertion utilities.
 * Acts as a central hub for different types of assertions used in tests.
 */
export class Asserter {
  constructor(private readonly processAsserter: ProcessAsserter) {}

  public get process(): ProcessAsserter {
    return this.processAsserter;
  }

  /**
   * NOTE: dont forget to 'await' this method.
   *
   * Repeatedly invokes the provided async assertion until it passes or times out.
   * This is useful when we need to wait for something to happen.
   *
   * @param assertion     - A zero-arg function that returns a Promise and throws on failure.
   * @param retryOn       - Array of Error constructors that are safe to retry on (or their subclasses).
   * @param totalTimeoutMs - Total time to retry before giving up (default 10 000ms).
   * @param intervalMs     - Wait between attempts (default 100ms).
   * @param description   - Optional description of assertion for logging purposes.
   *
   * @throws RetryAssertionError when retries exhaust or a non-retryable error occurs.
   */
  async retryAssert(
    assertion: () => Promise<void>,
    retryOn: Array<new (...args: any[]) => Error>,
    totalTimeoutMs = 10_000,
    intervalMs = 100,
    description: string = ''
  ): Promise<void> {
    const start = Date.now();
    let attempts = 0;
    let lastError: Error | null = null;

    while (true) {
      attempts += 1;

      try {
        await assertion();

        return; // success
      } catch (err: any) {
        const elapsed = Date.now() - start;
        lastError = err instanceof Error ? err : new Error(String(err));

        // If this error isn’t an instance of any retryOn, bail immediately
        const isRetryable = retryOn.some((cls) => lastError instanceof cls);
        if (!isRetryable) {
          throw new RetryAssertionError(
            `Assertion threw non-retryable error after ${elapsed}ms (attempt ${attempts}), lastError: ${lastError}`,
            lastError,
            elapsed,
            attempts
          );
        }

        // If we’ve exceeded our timeout, throw inal error
        if (elapsed >= totalTimeoutMs) {
          let message = `Assertion still failing after ${elapsed}ms and ${attempts} attempts`;

          if (description) {
            message += `. Description=[${description}]`;
          }

          throw new RetryAssertionError(message, lastError, elapsed, attempts);
        }

        // Otherwise wait and retry
        await new Promise((resolve) => setTimeout(resolve, intervalMs));
      }
    }
  }
}

/**
 * Thrown when a retried assertion ultimately fails.
 */
export class RetryAssertionError extends Error {
  public readonly cause: Error;
  public readonly totalTimeMs: number;
  public readonly attempts: number;

  constructor(message: string, cause: Error, totalTimeMs: number, attempts: number) {
    super(message);
    this.name = 'RetryAssertionError';
    this.cause = cause;
    this.totalTimeMs = totalTimeMs;
    this.attempts = attempts;

    Object.setPrototypeOf(this, RetryAssertionError.prototype);
  }
}
