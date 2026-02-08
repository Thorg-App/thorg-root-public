import { delay } from "@thorg/core-shared";

/**
 * Options for waitForCondition polling.
 */
export interface WaitForConditionOptions {
  /** Interval between condition checks in milliseconds. */
  checkIntervalMs: number;
  /** Maximum time to wait before throwing timeout error in milliseconds. */
  timeoutMs: number;
}

/**
 * Waits for a condition to become true using polling.
 * NO BLIND DELAYS - this actively checks the condition.
 *
 * @param condition - Function that returns true when the condition is met
 * @param options - Polling configuration (checkIntervalMs, timeoutMs)
 * @throws Error if the condition is not met within the timeout
 */
export async function waitForCondition(
  condition: () => boolean,
  options: WaitForConditionOptions
): Promise<void> {
  const startTime = Date.now();
  while (!condition()) {
    if (Date.now() - startTime > options.timeoutMs) {
      throw new Error(`Timeout waiting for condition after [${options.timeoutMs}ms]`);
    }

    await delay(options.checkIntervalMs)
  }
}
