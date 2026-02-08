/**
 * Outcome of waiting for kernel to settle.
 */
export type KernelSettleOutcome = 'SETTLED' | 'TIMED_OUT' | 'ERROR';

/**
 * Result of waiting for kernel to settle.
 */
export interface WaitForKernelSettledResult {
  readonly outcome: KernelSettleOutcome;
  /** Error or failure message if outcome is ERROR or TIMED_OUT */
  readonly failureMessage?: string;
}
