import { Out, OutFactory, Val, ValType, ValError } from '@thorg/core-shared';
import { ProcessStarter, ProcessStarterOptions, NO_TIMEOUT } from '../../core/util/process';
import { AbsoluteFilePath } from '../../core/file/path/AbsoluteFilePath';
import { promises as fsAsync } from 'fs';

/**
 * Result of Java executable validation.
 */
export interface JavaValidationResult {
  readonly isValid: boolean;
  readonly errorMessage?: string;
}

/**
 * Result of capturing Java version.
 */
export interface JavaVersionResult {
  readonly success: boolean;
  readonly version?: string;
  readonly errorMessage?: string;
}

/**
 * Helper class for gathering Java environment diagnostics.
 *
 * Used for troubleshooting when ThorgDevCli operations fail.
 */
export class JavaDiagnostics {
  private readonly out: Out;
  private readonly processStarter: ProcessStarter;

  constructor(processStarter: ProcessStarter, outFactory: OutFactory) {
    this.processStarter = processStarter;
    this.out = outFactory.getOutForClass('JavaDiagnostics');
  }

  /**
   * Validates that the Java executable exists and is accessible.
   *
   * @param javaPath The path to the Java executable.
   * @returns Validation result indicating if Java is valid.
   */
  async validateJavaExecutableAsync(javaPath: AbsoluteFilePath): Promise<JavaValidationResult> {
    this.out.debugNoWaiting(
      'validating_java_executable',
      new Val(javaPath.path, ValType.JAVA_COMMAND, 'javaPath')
    );

    // Check if file exists
    const exists = await javaPath.existsAsync();
    if (!exists) {
      const errorMessage = `Java executable does not exist at path=[${javaPath.path}]`;
      this.out.debugNoWaiting(
        'java_executable_not_found',
        new Val(javaPath.path, ValType.JAVA_COMMAND, 'javaPath')
      );
      return { isValid: false, errorMessage };
    }

    // Check if it's a file (not a directory)
    const isFile = await javaPath.isFile();
    if (!isFile) {
      const errorMessage = `Java path exists but is not a file: path=[${javaPath.path}]`;
      this.out.debugNoWaiting(
        'java_path_is_not_file',
        new Val(javaPath.path, ValType.JAVA_COMMAND, 'javaPath')
      );
      return { isValid: false, errorMessage };
    }

    // Check if file is executable (on Unix-like systems)
    try {
      await fsAsync.access(javaPath.path, fsAsync.constants.X_OK);
    } catch {
      const errorMessage = `Java file exists but is not executable: path=[${javaPath.path}]`;
      this.out.debugNoWaiting(
        'java_file_not_executable',
        new Val(javaPath.path, ValType.JAVA_COMMAND, 'javaPath')
      );
      return { isValid: false, errorMessage };
    }

    this.out.debugNoWaiting(
      'java_executable_validation_passed',
      new Val(javaPath.path, ValType.JAVA_COMMAND, 'javaPath')
    );

    return { isValid: true };
  }

  /**
   * Captures the Java version by running `java --version`.
   *
   * Used for diagnostics when CLI commands fail.
   *
   * @param javaPath The path to the Java executable.
   * @returns Result containing the Java version output or error info.
   */
  async captureJavaVersionAsync(javaPath: AbsoluteFilePath): Promise<JavaVersionResult> {
    this.out.debugNoWaiting(
      'capturing_java_version',
      new Val(javaPath.path, ValType.JAVA_COMMAND, 'javaPath')
    );

    const options: ProcessStarterOptions = {
      executable: javaPath.path,
      args: ['--version'],
      shell: false,
      processTimeout: 10000, // 10 second timeout for version check
      callbacks: {},
    };

    try {
      const processInstance = await this.processStarter.start(options);
      const result = await processInstance.completion;

      if (result.exitCode === 0) {
        const versionOutput = String(result.stdout || '').trim();
        this.out.debugNoWaiting(
          'java_version_captured',
          new Val(versionOutput, ValType.JAVA_VERSION, 'version')
        );
        return { success: true, version: versionOutput };
      } else {
        const stderr = String(result.stderr || '').trim();
        const errorMessage = `Java --version failed with exit code ${result.exitCode}: ${stderr}`;
        this.out.warnNoWaiting(
          'java_version_check_failed',
          new Val(result.exitCode, ValType.EXIT_CODE, 'exitCode'),
          new Val(stderr, ValType.THORG_SERVER_STDERR, 'stderr')
        );
        return { success: false, errorMessage };
      }
    } catch (err: unknown) {
      const errorMessage = err instanceof Error ? err.message : String(err);
      this.out.warnNoWaiting(
        'java_version_capture_error',
        new Val(javaPath.path, ValType.JAVA_COMMAND, 'javaPath'),
        new ValError(err instanceof Error ? err : new Error(String(err)))
      );
      return {
        success: false,
        errorMessage: `Failed to execute java --version: ${errorMessage}`,
      };
    }
  }

  /**
   * Gathers comprehensive diagnostic information about the Java environment.
   *
   * Combines validation and version capture into a single diagnostic summary.
   *
   * @param javaPath The path to the Java executable.
   * @returns A formatted diagnostic summary string.
   */
  async gatherDiagnosticsAsync(javaPath: AbsoluteFilePath): Promise<string> {
    const lines: string[] = [];
    lines.push('=== Java Diagnostics ===');
    lines.push(`Java path: [${javaPath.path}]`);

    // Validation check
    const validationResult = await this.validateJavaExecutableAsync(javaPath);
    lines.push(`Executable valid: [${validationResult.isValid}]`);
    if (!validationResult.isValid) {
      lines.push(`Validation error: [${validationResult.errorMessage}]`);
    }

    // Version check (only if validation passed)
    if (validationResult.isValid) {
      const versionResult = await this.captureJavaVersionAsync(javaPath);
      lines.push(`Version check success: [${versionResult.success}]`);
      if (versionResult.success) {
        lines.push(`Java version: [${versionResult.version}]`);
      } else {
        lines.push(`Version error: [${versionResult.errorMessage}]`);
      }
    }

    lines.push('========================');
    return lines.join('\n');
  }
}
