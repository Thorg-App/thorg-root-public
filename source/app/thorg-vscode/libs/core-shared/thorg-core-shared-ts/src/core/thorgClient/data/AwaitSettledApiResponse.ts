/**
 * API response from await settled endpoint.
 */
export interface AwaitSettledApiResponse {
  /** Whether the kernel reached a settled state (all events processed). */
  settled: boolean;
}
