import { EulaVersion } from '../version/EulaVersion';

/**
 * Prompts user to accept or reject EULA.
 *
 * Implementations of this interface handle platform-specific user interaction
 * to obtain an acceptance decision from the user.
 */
export interface EulaAcceptancePrompt {
  /**
   * Prompt user to accept or reject the EULA.
   *
   * The prompt should clearly present the choice to the user and
   * provide context about version updates if applicable.
   *
   * @param eulaVersion - Current EULA version being prompted for
   * @param previousVersion - Previously accepted version (if any), used to
   *                          inform the user that they are updating acceptance
   * @returns true if user accepted, false if rejected or cancelled
   */
  promptForAcceptance(eulaVersion: EulaVersion, previousVersion?: EulaVersion): Promise<boolean>;
}
