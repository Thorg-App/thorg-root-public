/**
 * Progress update payload
 */
export interface AsgardProgressUpdate {
  /** Progress percentage (0-100) */
  progressOutOf100?: number;

  /** Current status message */
  message?: string;
}
