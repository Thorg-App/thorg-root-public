import { AbsoluteFilePath } from '../../file';

export interface ProcessCallbacks {
  /**
   * Optional callback invoked with data chunks from the process's standard output (stdout).
   * @param data - A string containing the data chunk from stdout.
   */
  readonly onStdOut?: (data: string) => void;

  /**
   * Optional callback invoked with data chunks from the process's standard error (stderr).
   * @param data - A string containing the data chunk from stderr.
   */
  readonly onStdErr?: (data: string) => void;

  /**
   * Optional callback invoked when the process exits.
   * @param code - The exit code of the process. Null if the process exited due to a signal.
   * @param signal - The signal that caused the process to exit. Null if the process exited normally.
   */
  readonly onExit?: (code: number | null, signal: NodeJS.Signals | null) => void;

  /**
   * Optional callback invoked if the underlying child_process.ChildProcess emits an 'error' event.
   * This typically happens for errors like ENOENT (command not found after a spawn attempt).
   * Note: `execa` also rejects its main promise for such errors. This callback provides an
   * additional event-based way to handle it.
   * @param error - The error object.
   */
  readonly onSpawnError?: (error: Error) => void;
}

/** Disable timeout (maps directly to Execa’s `0` = no timeout). */
export const NO_TIMEOUT = 0 as const;

/**
 * A timeout value in milliseconds, or the special NO_TIMEOUT to disable timing out.
 */
export type ProcessTimeout = number | typeof NO_TIMEOUT;

/**
 * Options for starting a new process via {@link ProcessStarter}.
 */
export interface ProcessStarterOptions {
  /** The command or executable to run. */
  readonly executable: string;

  /** Arguments to pass to the executable. */
  readonly args?: readonly string[];

  /** Current working directory for the process. */
  readonly cwd?: AbsoluteFilePath;

  /** Environment variables for the process. These will be merged with `process.env`. */
  readonly env?: NodeJS.ProcessEnv;

  /**
   * If `true`, runs command inside of a shell. Uses `/bin/sh` on UNIX and `cmd.exe` on Windows.
   * A different shell can be specified as a string.
   * See `execa` documentation for more details.
   * @default false
   */
  readonly shell?: boolean | string;

  readonly callbacks: ProcessCallbacks;

  /**
   * Milliseconds to wait for the process to exit. If the process runs longer,
   * it will be killed. This is useful for short-lived commands.
   * See `execa` documentation for the `timeout` option.
   * @default 0 (no timeout)
   */
  readonly processTimeout: ProcessTimeout;
}
