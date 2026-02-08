import { EulaAcceptanceState } from './EulaAcceptanceState';

/**
 * Manager for tracking EULA (End-User License Agreement) acceptance.
 *
 * This interface provides methods to:
 * - Check if and when the user accepted the EULA
 * - Record EULA acceptance for a specific version
 * - Reset acceptance state (primarily for testing)
 *
 * The acceptance is machine-scoped, meaning each machine where the extension
 * is installed requires separate acceptance.
 */
export interface EulaAcceptanceManager {
  /**
   * Get current EULA acceptance state.
   *
   * @returns The current acceptance state including whether accepted,
   *          which version, and when.
   */
  getState(): Promise<EulaAcceptanceState>;

  /**
   * Mark EULA as accepted for a specific version.
   *
   * @param eulaVersion The semantic version string of the EULA being accepted
   *                    (e.g., "1.0.0", "2.0.0")
   */
  markAsAccepted(eulaVersion: string): Promise<void>;

  /**
   * Reset acceptance state.
   *
   * This clears all stored acceptance information. Primarily useful for testing.
   */
  reset(): Promise<void>;
}
