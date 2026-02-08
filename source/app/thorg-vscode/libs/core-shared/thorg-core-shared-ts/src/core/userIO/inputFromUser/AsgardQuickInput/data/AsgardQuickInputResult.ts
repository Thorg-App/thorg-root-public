/**
 * Result from quick input operation
 */
export interface AsgardQuickInputResult {
  /** The input value if successful, undefined if cancelled */
  value?: string;

  /** Whether the operation was cancelled */
  cancelled: boolean;
}
