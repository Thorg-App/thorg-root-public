import { Branded } from '@thorg/core-shared';

/**
 * EULA version in YYYY-MM-DD format.
 *
 * This branded type ensures type safety when working with EULA versions
 * and prevents mixing with regular strings.
 *
 * @example
 * const version = EulaVersion.fromString('2025-09-01');
 */
export type EulaVersion = Branded<string, 'EulaVersion'>;

export namespace EulaVersion {
  /**
   * Create EulaVersion from string.
   *
   * Validates that the version follows YYYY-MM-DD format.
   *
   * @param version - Version string in YYYY-MM-DD format (e.g., "2025-09-01")
   * @returns Branded EulaVersion type
   * @throws Error if format is invalid
   */
  export function fromString(version: string): EulaVersion {
    // Validate YYYY-MM-DD format
    const datePattern = /^\d{4}-\d{2}-\d{2}$/;
    if (!datePattern.test(version)) {
      throw new Error(
        `Invalid EULA version format: ${version}. Expected YYYY-MM-DD format (e.g., "2025-09-01")`
      );
    }
    return version as EulaVersion;
  }

  /**
   * Convert EulaVersion to plain string.
   *
   * @param version - EulaVersion to convert
   * @returns Plain string representation
   */
  export function toString(version: EulaVersion): string {
    return version as string;
  }
}
