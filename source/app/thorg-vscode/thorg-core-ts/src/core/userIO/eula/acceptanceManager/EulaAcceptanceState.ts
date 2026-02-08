/**
 * Represents the state of EULA acceptance for the user on this machine.
 *
 * This tracks whether the user has accepted the End-User License Agreement
 * and which version they accepted.
 */
export interface EulaAcceptanceState {
  /** Whether user has accepted any version of EULA */
  readonly hasAccepted: boolean;

  /** The EULA version that was accepted:
   *
   * Semantic version string like "1.0.0",
   * Or date based versioning like YYYY-MM-DD 2025-09-02
   * */
  readonly acceptedVersion: string | undefined;

  /** Timestamp when EULA was accepted (ISO 8601 string) */
  readonly acceptedAt: string | undefined;
}
