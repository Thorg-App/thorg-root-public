import { EulaVersion } from '../version/EulaVersion';

/**
 * Presents EULA content to user.
 *
 * Implementations of this interface handle platform-specific presentation
 * of the EULA document to the user (e.g., opening in editor, browser, etc.).
 */
export interface EulaPresenter {
  /**
   * Show EULA markdown content to user in readonly mode.
   *
   * The presenter should display the EULA in a way that allows the user
   * to review the content before making an acceptance decision.
   *
   * @param eulaVersion - Current EULA version being shown
   * @param previousVersion - Previously accepted version (if any), used to
   *                          provide context to the user about version updates
   */
  showEula(eulaVersion: EulaVersion, previousVersion?: EulaVersion): Promise<void>;
}
