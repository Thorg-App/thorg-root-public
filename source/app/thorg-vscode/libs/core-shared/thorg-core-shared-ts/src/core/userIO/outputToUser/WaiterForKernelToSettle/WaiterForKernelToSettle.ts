import { WaitForKernelSettledRequest, WaitForKernelSettledResult } from './data';

/**
 * Waits for kernel to settle after operations, showing progress to user.
 *
 * Used after operations that trigger asynchronous kernel processing
 * (e.g., vault registration, file modifications) to ensure consistency
 * before proceeding.
 *
 * Implementation displays an indeterminate progress spinner.
 * Cancellation is NOT supported.
 *
 * @example
 * ```ts
 * const result = await waiter.waitForSettle({
 *   message: 'Registering vault - Indexing notes',
 *   timeoutMillis: 30000,
 * });
 * if (result.outcome === 'SETTLED') {
 *   // proceed
 * }
 * ```
 */
export interface WaiterForKernelToSettle {
  /**
   * Wait for kernel to settle, showing progress to user.
   *
   * @param request - Contains message to display and timeout
   * @returns Result indicating whether kernel settled, timed out, or errored
   */
  waitForSettle(request: WaitForKernelSettledRequest): Promise<WaitForKernelSettledResult>;
}
