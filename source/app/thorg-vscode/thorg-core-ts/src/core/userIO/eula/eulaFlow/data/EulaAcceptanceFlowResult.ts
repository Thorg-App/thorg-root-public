/**
 * Result of EULA acceptance flow.
 *
 * This data class encapsulates the outcome of the EULA acceptance process,
 * indicating whether the user has accepted the EULA and the extension can proceed.
 *
 * Similar pattern to InitialSetupFlowResult.
 */
export class EulaAcceptanceFlowResult {
  private constructor(public readonly isAccepted: boolean) {}

  /**
   * Create a result indicating EULA was accepted.
   *
   * @returns Result with isAccepted = true
   */
  static accepted(): EulaAcceptanceFlowResult {
    return new EulaAcceptanceFlowResult(true);
  }

  /**
   * Create a result indicating EULA was rejected.
   *
   * @returns Result with isAccepted = false
   */
  static rejected(): EulaAcceptanceFlowResult {
    return new EulaAcceptanceFlowResult(false);
  }
}
