/**
 * Represents the result of a ThorgDevCli execution.
 */
export interface ThorgDevCliResult {
  /** Collected standard output from the CLI execution. */
  readonly stdout: string;

  /** Collected standard error from the CLI execution. */
  readonly stderr: string;

  /** The exit code of the CLI process. Null if the process exited due to a signal. */
  readonly exitCode: number | null;

  /** The signal that caused the process to exit, if any. Null if the process exited normally. */
  readonly signal: NodeJS.Signals | null;

  /** True if the CLI command executed successfully (typically exit code 0), false otherwise. */
  readonly isSuccess: boolean;

  /**
   * An Error object if the process failed to start, timed out,
   * or if an unhandled error occurred during its execution.
   * This is populated from `ExecaError` if `process.completion` rejects.
   */
  readonly error?: Error;

  /** The full command string that was attempted (e.g., "java -jar ..."). */
  readonly command: string;

  /** The arguments passed to the executable (e.g., ["-jar", "path/to.jar", "cliArg"]). */
  readonly commandArgs: readonly string[];
}
