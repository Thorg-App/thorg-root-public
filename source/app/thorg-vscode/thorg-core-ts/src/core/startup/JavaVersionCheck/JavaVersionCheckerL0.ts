import { JavaVersionCheckResult, JavaVersionCheckSource } from './JavaVersionCheckResult';
import { JavaVersionParser } from './JavaVersionParser';
import { ProcessStarter, ProcessStarterOptions } from '../../util/process';
import { ThorgCoreConstants } from '../../ThorgCoreConstants';

/**
 * Responsible for checking the installed Java version and determining if it meets
 * the minimum requirements for Thorg.
 * It first tries `java -XshowSettings:properties -version` for a more reliable parse,
 * then falls back to `java -version`.
 */
export class JavaVersionCheckerL0 {
  readonly requiredMajorVersion = ThorgCoreConstants.MIN_JAVA_VERSION;
  readonly javaVersionParser = new JavaVersionParser();
  private readonly processStarter: ProcessStarter;

  constructor(processStarter: ProcessStarter) {
    this.processStarter = processStarter;
  }

  /**
   * Checks if the installed Java version meets the minimum requirements using the specified executable.
   * It first attempts to use `java -XshowSettings:properties -version`. If that fails
   * to yield a clearly parsable `java.version` property (including a major version),
   * it falls back to the `java -version` command.
   *
   * @param executable The path to the Java executable to check. Defaults to 'java'.
   * @returns Promise resolving to a {@link JavaVersionCheckResult}
   */
  public async check(executable: string = 'java'): Promise<JavaVersionCheckResult> {
    const propertiesResult = await this.checkWithPropertiesCommand(executable);

    // If the properties command yielded a result with a parsed major version, use it.
    if (propertiesResult && propertiesResult.majorVersion !== null) {
      return propertiesResult;
    }

    // Otherwise, fall back to the standard `java -version` command.
    // This covers cases where:
    // 1. `java -XshowSettings:properties -version` command execution failed.
    // 2. `java.version` property was not found in the output.
    // 3. `java.version` was found, but its major version could not be determined from the string.
    return this.checkWithVersionCommand(executable);
  }

  private async executeJavaCommand(
    executable: string,
    args: string[]
  ): Promise<{ stdout: string; stderr: string }> {
    const options: ProcessStarterOptions = {
      executable: executable,
      args: args,
      env: { LANG: 'C', LC_ALL: 'C' }, // DefaultProcessStarter will merge this with process.env
      processTimeout: 5000,
      callbacks: {
        // Provide dummy callbacks to ensure stdout/stderr are piped
        onStdOut: () => {},
        onStdErr: () => {},
      },
    };

    try {
      const process = await this.processStarter.start(options);
      // process.completion is Promise<Result> from execa
      // Result contains stdout, stderr, exitCode etc.
      const result = await process.completion;
      return {
        stdout: result.stdout as string, // Assuming string output
        stderr: result.stderr as string, // Assuming string output
      };
    } catch (error: any) {
      // This error will likely be an ExecaError if process.completion rejects.
      // ExecaError contains message, shortMessage, stdout, stderr, exitCode, etc.
      // The original code structure implies that if exec() 's error callback arg is set,
      // then stdout/stderr from callback args are still passed but the promise is rejected.
      // With execa, if it rejects, the error object itself contains stdout/stderr.
      // For the purpose of this refactor, if an error occurs (e.g. non-zero exit),
      // the promise from executeJavaCommand should reject, and the caller
      // (checkWithPropertiesCommand/checkWithVersionCommand) will handle it.
      // This matches the original behavior of rejecting if exec's error object was present.
      throw error;
    }
  }

  /**
   * Attempts to determine Java version using `java -XshowSettings:properties -version`.
   * This command outputs Java system properties, including `java.version`.
   * @returns A {@link JavaVersionCheckResult} if version is successfully parsed with a major version, otherwise null.
   */
  private async checkWithPropertiesCommand(executable: string): Promise<JavaVersionCheckResult | null> {
    try {
      // `java -XshowSettings:properties -version` outputs properties to stderr.
      const { stderr } = await this.executeJavaCommand(executable, ['-XshowSettings:properties', '-version']);
      const { fullVersion, major } = this.javaVersionParser.parseJavaVersionFromProperties(stderr);

      // We consider it a success if both fullVersion and a non-null major version are parsed.
      if (fullVersion && major !== null) {
        return {
          detectedVersion: fullVersion,
          majorVersion: major,
          isSupported: major >= this.requiredMajorVersion,
          requiredMajorVersion: this.requiredMajorVersion,
          versionCheckSource: JavaVersionCheckSource.WithPropertiesCommand,
        };
      }
      // If parsing failed to yield a full version string or a non-null major version,
      // return null to indicate that the fallback strategy should be used.
      return null;
    } catch (error: any) {
      // Command failed (e.g., Java not found, or the command itself errored out).
      // Return null to trigger the fallback strategy. We don't create an error message here,
      // as the fallback might succeed.
      return null;
    }
  }

  /**
   * Attempts to determine Java version using the traditional `java -version` command.
   * This is the fallback strategy.
   * @returns A {@link JavaVersionCheckResult}.
   */
  private async checkWithVersionCommand(executable: string): Promise<JavaVersionCheckResult> {
    try {
      const { stdout, stderr } = await this.executeJavaCommand(executable, ['-version']);
      // `java -version` typically outputs its version information to stderr.
      const outputToParse = stderr || stdout;
      const { fullVersion, major } = this.javaVersionParser.parseJavaVersionOutput(outputToParse);

      if (fullVersion === null || major === null) {
        const outputPreview = outputToParse ? outputToParse.split(/\r?\n/)[0] : 'No output received';
        return {
          detectedVersion: fullVersion, // Can be non-null if major is null (e.g. "alpha.0.1")
          majorVersion: null,
          isSupported: false,
          errorMessage: `Could not parse Java version from '${executable} -version' output: ${outputPreview}`,
          requiredMajorVersion: this.requiredMajorVersion,
          versionCheckSource: JavaVersionCheckSource.PlainVersionCommand,
        };
      }

      return {
        detectedVersion: fullVersion,
        majorVersion: major,
        isSupported: major >= this.requiredMajorVersion,
        requiredMajorVersion: this.requiredMajorVersion,
        versionCheckSource: JavaVersionCheckSource.PlainVersionCommand,
      };
    } catch (error: any) {
      // This is the final point of failure if both strategies fail to execute the command.
      return {
        detectedVersion: null,
        majorVersion: null,
        isSupported: false,
        errorMessage: `Java command '${executable} -version' failed or not found. Error: ${error.message}`,
        requiredMajorVersion: this.requiredMajorVersion,
        versionCheckSource: JavaVersionCheckSource.PlainVersionCommand,
      };
    }
  }
}
