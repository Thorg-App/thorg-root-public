import { AbsoluteFilePath } from '../../core/file/path/AbsoluteFilePath';

/**
 * Options for configuring a ThorgDevCli run.
 */
export interface ThorgDevCliRunOptions {
  /** Class name of the main method to run.
   *
   *  Example: [com.thorg.devCli.shellWrapped.testSetup.CreateNewThorgWorkspaceForTestsMainKt]
   *  (notice how the 'main ()' method in kotlin-file gets [Kt] added at the end)
   *  */
  readonly mainClassNameFullyResolved: string;

  /**
   * arguments to pass to main method. */
  readonly cliArgs: string[];

  /**
   * (Optional) Current working directory for the CLI process.
   * If not provided, it will likely default to the CWD of the parent Node.js process,
   * or can be explicitly set by the ProcessStarter implementation.
   */
  readonly cwd?: AbsoluteFilePath;

  /**
   * (Optional) Additional environment variables to set for the CLI process.
   * These will be merged with the current process's environment.
   */
  readonly env?: NodeJS.ProcessEnv;

  /**
   * (Optional) Timeout in milliseconds for the CLI process.
   * Defaults to NO_TIMEOUT (0), meaning no timeout.
   */
  readonly timeoutMs?: number;

  /**
   * The absolute path to the Java executable.
   * Required. Should point to Java 21 (typically from JAVA_21_HOME environment variable).
   */
  readonly javaExecutablePath: AbsoluteFilePath;

  /**
   * (Optional) Callback invoked with data chunks from the process's standard output (stdout).
   * This is useful for real-time processing or logging of output.
   * The full stdout will also be available in `ThorgDevCliResult`.
   */
  readonly onStdOut?: (data: string) => void;

  /**
   * (Optional) Callback invoked with data chunks from the process's standard error (stderr).
   * This is useful for real-time processing or logging of error output.
   * The full stderr will also be available in `ThorgDevCliResult`.
   */
  readonly onStdErr?: (data: string) => void;
}
