/**
 * Request to wait for kernel to settle with UI feedback.
 */
export interface WaitForKernelSettledRequest {
  /** Message to display while waiting (e.g., "Registering vault - Indexing notes") */
  readonly message: string;
  /** Maximum time to wait in milliseconds */
  readonly timeoutMillis: number;
}
