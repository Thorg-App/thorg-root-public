import { EulaVersion } from './EulaVersion';

/**
 * Provider for current EULA version.
 *
 * Implementations of this interface determine where and how the current
 * EULA version is retrieved (e.g., from a file, remote server, etc.).
 */
export interface EulaVersionProvider {
  /**
   * Get the current EULA version.
   *
   * @returns Current EULA version in YYYY-MM-DD format
   * @throws Error if version cannot be determined
   */
  getCurrentVersion(): Promise<EulaVersion>;
}
