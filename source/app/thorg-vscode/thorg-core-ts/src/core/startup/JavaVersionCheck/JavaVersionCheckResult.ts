/**
 * Result of a Java version check operation.
 */
export interface JavaVersionCheckResult {
  /** The full version string detected from `java -version` command, e.g., "21.0.1". Null if not found or not parsable. */
  readonly detectedVersion: string | null;

  /** The parsed major Java version, e.g., 21. Null if not parsable. */
  readonly majorVersion: number | null;

  /** True if Java version is 21 or higher, false otherwise. */
  readonly isSupported: boolean;

  /** An error message if Java is not found or the version is unparsable. */
  readonly errorMessage?: string;

  /**
   * Major version that is required. */
  readonly requiredMajorVersion: number;

  readonly versionCheckSource: JavaVersionCheckSource;
}

export enum JavaVersionCheckSource {
  /** The version was detected using the `java -XshowSettings:properties -version` command. */
  WithPropertiesCommand = 'WithPropertiesCommand',

  /** The version was detected using the traditional `java -version` command. */
  PlainVersionCommand = 'PlainVersionCommand',
}
