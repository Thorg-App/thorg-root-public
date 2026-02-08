/**
 * Result of a confirmation dialog.
 * Using enum instead of boolean for self-documenting code.
 */
export enum ConfirmationResult {
  /** User confirmed (selected "Yes" or equivalent) */
  CONFIRMED = 'CONFIRMED',
  /** User declined or dismissed the dialog */
  NOT_CONFIRMED = 'NOT_CONFIRMED',
}

/**
 * Configuration for a confirmation dialog.
 */
export interface AsgardQuickConfirmationConfig {
  /** The question to ask the user (e.g., "Delete this file?") */
  question: string;

  /**
   * Optional title for the dialog.
   * Defaults to "Confirm" if not provided.
   */
  title?: string;

  /**
   * Optional label for the confirmation choice.
   * Defaults to "Yes" if not provided.
   */
  confirmLabel?: string;

  /**
   * Optional label for the decline choice.
   * Defaults to "No" if not provided.
   */
  declineLabel?: string;
}

/**
 * Simple confirmation dialog abstraction.
 *
 * Provides a clean, VSCode-agnostic interface for yes/no confirmation dialogs.
 *
 * Usage:
 * ```typescript
 * const factory = new AsgardQuickConfirmationFactoryVSC(quickPickFactory);
 * const result = await factory.confirm({
 *   question: 'Are you sure you want to delete this file?',
 * });
 *
 * if (result === ConfirmationResult.CONFIRMED) {
 *   // proceed with deletion
 * }
 * ```
 */
export interface AsgardQuickConfirmationFactory {
  /**
   * Show a confirmation dialog and wait for user response.
   *
   * @param config - Configuration for the confirmation dialog
   * @returns CONFIRMED if user confirmed, NOT_CONFIRMED if declined or dismissed
   */
  confirm(config: AsgardQuickConfirmationConfig): Promise<ConfirmationResult>;
}
