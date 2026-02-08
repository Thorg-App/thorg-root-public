import { Readable } from 'stream';
import type { ResultPromise, Result } from 'execa';
import { Out, Val, ValType, ValError, OutFactory } from '@thorg/core-shared';
import { Process } from './Process';
import { ProcessError } from './ProcessError';
import { ProcessErrorMessages } from './ProcessErrorMessages';

/**
 * Default implementation of Process using execa.
 *
 * ## Cross-Platform Signal Handling
 *
 * This implementation provides consistent behavior across Unix and Windows despite their
 * fundamentally different signal handling mechanisms:
 *
 * - **Unix/Linux/macOS**: SIGTERM is delivered to the process, which can intercept it via
 *   `process.on('SIGTERM', ...)` and perform graceful cleanup before exiting.
 *
 * - **Windows**: SIGTERM results in immediate forceful termination (equivalent to SIGKILL).
 *   Windows does not support POSIX signals - the process cannot intercept or handle SIGTERM.
 *   For graceful shutdown on Windows, use IPC-based mechanisms instead.
 *
 * ## Completion Promise Semantics
 *
 * The `completion` promise resolves for both normal exits AND signal terminations. This differs
 * from raw execa behavior (which rejects on signal termination) because:
 *
 * 1. Intentional termination via `requestToStop()` is normal control flow, not an error
 * 2. Callers shouldn't need platform-specific try/catch for expected termination
 * 3. The resolved Result still contains all process info (exitCode, signal, stdout, stderr)
 *
 * @see https://github.com/ehmicky/cross-platform-node-guide/blob/main/docs/6_networking_ipc/signals.md
 * @see https://github.com/sindresorhus/execa
 */
export class DefaultProcess implements Process {
  private readonly execaProcess: ResultPromise;
  private readonly out: Out;
  private requestStopInProgress: boolean = false;

  public readonly completion: Promise<Result>;

  constructor(execaProcess: ResultPromise, outFactory: OutFactory) {
    this.execaProcess = execaProcess;
    this.out = outFactory.getOutForClass("DefaultProcess");

    this.completion = this.createCompletionPromise(execaProcess);
  }

  /**
   * Wraps the execa ResultPromise to resolve on signal termination instead of rejecting.
   *
   * ## Why This Is Needed
   *
   * Execa treats any signal termination (SIGTERM, SIGKILL, etc.) as an error and rejects
   * its promise with an ExecaError. However, for our use case:
   *
   * - `requestToStop()` intentionally sends SIGTERM
   * - The process terminating after SIGTERM is the expected outcome, not an error
   * - Callers should be able to `await completion` without try/catch for this case
   *
   * ## Implementation
   *
   * We catch rejections and check `isTerminated` flag on the error object. If true,
   * we return the error as the result (it implements the Result interface with all
   * process info). Other errors (spawn failures, etc.) are re-thrown.
   */
  private createCompletionPromise(execaProcess: ResultPromise): Promise<Result> {
    return execaProcess.catch((error: unknown) => {
      if (this.isTerminatedBySignal(error)) {
        // ExecaError implements Result interface - contains exitCode, signal, stdout, stderr, etc.
        return error as Result;
      }
      // Re-throw actual errors: spawn failures, command not found, permissions, etc.
      throw error;
    });
  }

  /**
   * Checks if an error represents a process terminated by a signal.
   *
   * Execa sets `isTerminated: true` on errors when the process was killed by a signal
   * (SIGTERM, SIGKILL, SIGINT, etc.). This is true on both Unix (where signals work
   * as expected) and Windows (where SIGTERM/SIGKILL cause immediate termination).
   */
  private isTerminatedBySignal(error: unknown): boolean {
    return (
      error !== null &&
      typeof error === 'object' &&
      'isTerminated' in error &&
      (error as { isTerminated: boolean }).isTerminated === true
    );
  }

  isProcessRunning(): boolean {
    return this.exitCode === null && !this.killed;
  }

  get pid(): number | undefined {
    return this.execaProcess.pid;
  }

  get stdout(): Readable | null {
    return this.execaProcess.stdout;
  }

  get stderr(): Readable | null {
    return this.execaProcess.stderr;
  }

  get exitCode(): number | null {
    return this.execaProcess.exitCode;
  }

  get killed(): boolean {
    return this.execaProcess.killed;
  }

  /** @inheritdoc */
  async requestToStop(): Promise<void> {
    if (this.requestStopInProgress) {
      this.out.debugNoWaiting('request_to_stop_already_in_progress', new Val(this.pid, ValType.PROCESS_ID, 'pid'));
      return;
    }

    // Check if the process is in a state where sending SIGTERM makes sense.
    // `this.execaProcess.killed` is true if the process has been signaled or killed.
    // `this.execaProcess.exitCode !== null` means it has already exited.
    if (!this.pid || this.execaProcess.exitCode !== null || this.execaProcess.killed) {
      this.out.infoNoWaiting(
        'process_not_running_or_no_pid_to_request_stop',
        new Val(this.pid, ValType.PROCESS_ID, 'pid'),
        new Val(this.execaProcess.exitCode, ValType.EXIT_CODE, 'exitCode'),
        new Val(this.execaProcess.killed, ValType.BOOLEAN, 'killed')
      );
      return;
    }

    this.requestStopInProgress = true;
    const pidToSignal = this.pid; // Capture PID in case it becomes undefined later

    this.out.infoNoWaiting(
      'attempting_to_request_process_stop_with_sigterm',
      new Val(pidToSignal, ValType.PROCESS_ID, 'pid')
    );

    try {
      // Attempt to send SIGTERM.
      // `execaProcess.kill()` returns true if the signal was sent, false if the process already exited.
      const sent = this.execaProcess.kill('SIGTERM');

      if (sent) {
        this.out.debugNoWaiting('sigterm_sent_to_process', new Val(pidToSignal, ValType.PROCESS_ID, 'pid'));
      } else {
        // This case implies the process exited between our initial checks and the kill() call,
        // or kill() determined it couldn't send the signal for other reasons (e.g., already dead).
        this.out.infoNoWaiting(
          'sigterm_not_sent_process_may_have_already_exited',
          new Val(pidToSignal, ValType.PROCESS_ID, 'pid'),
          new Val(this.execaProcess.exitCode, ValType.EXIT_CODE, 'exitCode'),
          new Val(this.execaProcess.killed, ValType.BOOLEAN, 'killed')
        );
      }
      // The promise resolves regardless of whether 'sent' is true or false,
      // as the request has been made or deemed unnecessary.
      // Actual exit confirmation is via `completion` or `onExit`.
    } catch (err: unknown) {
      // This catch block handles errors from the `this.execaProcess.kill()` call itself.
      this.out.errorNoWaiting(
        ProcessErrorMessages.PROCESS_STOP_REQUEST_FAILED,
        new Val(pidToSignal, ValType.PROCESS_ID, 'pid'),
        new ValError(err)
      );
      throw new ProcessError({
        message: ProcessErrorMessages.PROCESS_STOP_REQUEST_FAILED,
        cause: err instanceof Error ? err : new Error(String(err)),
        values: [new Val(pidToSignal, ValType.PROCESS_ID, 'pid')],
      });
    } finally {
      this.requestStopInProgress = false;
    }
  }
}
