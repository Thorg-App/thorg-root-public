import { Readable } from 'stream';
import type { Result } from 'execa';

/**
 * Represents an external process that has been started.
 * Provides methods to interact with and monitor the process.
 */
export interface Process {
  /**
   * The Process ID (PID) of the started process.
   * Might be undefined if the process failed to spawn in a way that a PID was not assigned.
   */
  readonly pid: number | undefined;

  /**
   * Attempts to stop the process by sending a SIGTERM signal.
   *
   * ## Cross-Platform Behavior
   *
   * **Unix/Linux/macOS**: SIGTERM allows the process to handle the signal gracefully,
   * perform cleanup, and exit. The process can intercept SIGTERM and decide how to respond.
   *
   * **Windows**: SIGTERM results in immediate forceful termination. Windows does not support
   * POSIX signals - SIGTERM behaves identically to SIGKILL, terminating the process immediately
   * without invoking any signal handlers. For graceful shutdown on Windows, consider using
   * IPC-based termination mechanisms instead.
   *
   * ## Safety Note
   *
   * This method only sends SIGTERM and does not escalate to SIGKILL. This prevents a rare but
   * potentially destructive PID-reuse race condition where a delayed force-kill could terminate
   * an unrelated process that reused the PID.
   *
   * @returns Resolves once SIGTERM has been sent, or if the process was already not running.
   *          Does not guarantee the process has exited - use `completion` or `onExit` callback
   *          to confirm actual process exit.
   * @throws {ProcessError} if sending the SIGTERM signal fails.
   */
  requestToStop(): Promise<void>;

  /**
   * The standard output (stdout) stream of the process.
   * Null if stdio is configured not to pipe stdout.
   */
  readonly stdout: Readable | null;

  /**
   * The standard error (stderr) stream of the process.
   * Null if stdio is configured not to pipe stderr.
   */
  readonly stderr: Readable | null;

  /**
   * A Promise that resolves when the process finishes.
   *
   * ## Resolution Behavior
   *
   * - **Normal exit (code 0)**: Resolves with `Result` containing stdout, stderr, etc.
   * - **Signal termination** (e.g., via `requestToStop()`): Resolves with `Result`.
   *   This includes both graceful termination on Unix and forceful termination on Windows.
   * - **Spawn/execution errors** (command not found, permissions, etc.): Rejects with error.
   *
   * ## Design Rationale
   *
   * Signal termination resolves (rather than rejects) because intentional process termination
   * via `requestToStop()` is a normal control flow, not an error. Callers can simply `await`
   * completion without needing try/catch for expected termination scenarios.
   *
   * The resolved `Result` object contains process details including `exitCode`, `signal`,
   * `stdout`, `stderr`, and `isTerminated` flag for distinguishing termination causes.
   *
   * ## Cross-Platform Consistency
   *
   * This behavior is consistent across Unix and Windows, despite their different signal
   * handling mechanisms. On both platforms, `await process.completion` after `requestToStop()`
   * will resolve successfully.
   */
  readonly completion: Promise<Result>;

  /** The exit code of the process, or null if it has not exited or exited due to a signal. */
  readonly exitCode: number | null;

  /** True if the process was killed, either by a signal or other means. */
  readonly killed: boolean;

  isProcessRunning(): boolean;
}
