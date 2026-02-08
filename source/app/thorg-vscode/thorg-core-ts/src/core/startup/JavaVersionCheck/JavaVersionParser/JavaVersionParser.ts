export class JavaVersionParser {
  /**
   * Helper function to parse a version string (e.g., "17.0.1", "1.8.0_292") into full version and major.
   * @param versionString - The version string to parse.
   * @returns Object containing the full version string and major version number.
   */
  private parseVersionString(versionString: string): { fullVersion: string | null; major: number | null } {
    if (!versionString) {
      return { fullVersion: null, major: null };
    }

    const parts = versionString.split(/[._-]/); // Split by '.', '_', or '-'

    if (parts.length > 0) {
      const firstPartInt = parseInt(parts[0], 10);
      if (!isNaN(firstPartInt)) {
        if (firstPartInt === 1 && parts.length > 1) {
          // For versions like "1.8.0_x", major is 8
          const secondPartInt = parseInt(parts[1], 10);
          if (!isNaN(secondPartInt)) {
            return { fullVersion: versionString, major: secondPartInt };
          }
        } else {
          // For versions like "11.0.x" or "17.0.x", major is 11 or 17
          return { fullVersion: versionString, major: firstPartInt };
        }
      }
    }
    // Parsable version string, but not major version
    return { fullVersion: versionString, major: null };
  }

  /**
   * Parses the output of the `java -version` command to extract version information.
   *
   * @param javaOutput - The raw output from the `java -version` command
   * @returns Object containing the full version string and major version number
   */
  parseJavaVersionOutput(javaOutput: string): { fullVersion: string | null; major: number | null } {
    // Typical outputs:
    // openjdk version "17.0.1" 2021-10-19 LTS
    // java version "11.0.12" 2021-07-20
    // java version "1.8.0_292"
    const versionRegex = /(?:openjdk|java) version "([^"]+)"/;
    const match = javaOutput.match(versionRegex);

    if (!match || !match[1]) {
      return { fullVersion: null, major: null };
    }

    const fullVersionString = match[1];
    return this.parseVersionString(fullVersionString);
  }

  /**
   * Parses the output of `java -XshowSettings:properties -version` to find the `java.version` property.
   *
   * @param propertiesOutput - The raw output from the command (typically stderr).
   * @returns Object containing the full version string and major version number, or nulls if not found/parsable.
   */
  parseJavaVersionFromProperties(propertiesOutput: string): { fullVersion: string | null; major: number | null } {
    const propertyRegex = /^\s*java\.version\s*=\s*(.*)\s*$/m; // m for multiline
    const match = propertiesOutput.match(propertyRegex);

    if (!match || !match[1]) {
      return { fullVersion: null, major: null };
    }

    const fullVersionString = match[1].trim();
    if (!fullVersionString) {
      // Handle cases like "java.version = " (empty value)
      return { fullVersion: null, major: null };
    }

    return this.parseVersionString(fullVersionString);
  }
}
