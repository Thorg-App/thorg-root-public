/**
 * API request to await for the kernel to settle.
 */
export interface AwaitSettledApiRequest {
  /** Maximum time in milliseconds to wait for settlement. */
  timeoutMillis: number;
}
