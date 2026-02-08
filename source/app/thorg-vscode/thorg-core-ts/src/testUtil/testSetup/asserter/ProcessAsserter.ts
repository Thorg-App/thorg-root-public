import { Process } from '../../../core';
import { ProcessUtil } from '../process/ProcessUtil';

export class ProcessAsserter {
  async shouldBeRunning(process: Process | null) {
    if (process === null) {
      throw new ProcessAssertionError('Expected a process, but received null.');
    }

    if (!process.isProcessRunning()) {
      throw new ProcessAssertionError(`Expected process with PID [${process.pid}] to be running, but it is not.`);
    }
  }

  async shouldNotBeRunning(process: Process | null) {
    if (process === null) {
      return;
    }
    if (process.isProcessRunning()) {
      throw new ProcessAssertionError(`Expected process with PID [${process.pid}] to not be running, but it is.`);
    }
  }

  /**
   * Asserts that a process with the given PID is running.
   *
   * @param pid - The PID to check
   * @param context - Optional context for the error message (e.g., "pre-existing server")
   * @throws ProcessAssertionError if the PID is not running
   */
  async pidShouldBeRunning(pid: number, context?: string): Promise<void> {
    const isRunning = await ProcessUtil.isPidRunning(pid);
    if (!isRunning) {
      const contextMsg = context ? ` (${context})` : '';
      throw new ProcessAssertionError(
        `Expected PID [${pid}]${contextMsg} to be running, but it is not.`
      );
    }
  }

  /**
   * Asserts that a process with the given PID is NOT running.
   *
   * @param pid - The PID to check
   * @param context - Optional context for the error message (e.g., "old server")
   * @throws ProcessAssertionError if the PID is still running
   */
  async pidShouldNotBeRunning(pid: number, context?: string): Promise<void> {
    const isRunning = await ProcessUtil.isPidRunning(pid);
    if (isRunning) {
      const contextMsg = context ? ` (${context})` : '';
      throw new ProcessAssertionError(
        `Expected PID [${pid}]${contextMsg} to NOT be running, but it is still running.`
      );
    }
  }

  /**
   * Asserts that a process is listening on the given port and returns its PID.
   *
   * @param port - The port to check
   * @returns The PID of the process listening on the port
   * @throws ProcessAssertionError if no process is listening on the port
   */
  async assertPidOnPort(port: number): Promise<number> {
    const pid = await ProcessUtil.tryFindPidOnPort(port);
    if (pid === null) {
      throw new ProcessAssertionError(
        `Expected a process to be listening on port [${port}], but no process was found.`
      );
    }
    return pid;
  }

  /**
   * Asserts that NO process is listening on the given port.
   *
   * @param port - The port to check
   * @throws ProcessAssertionError if a process is listening on the port
   */
  async assertNoProcessOnPort(port: number): Promise<void> {
    const pid = await ProcessUtil.tryFindPidOnPort(port);
    if (pid !== null) {
      throw new ProcessAssertionError(
        `Expected NO process on port [${port}], but found PID [${pid}].`
      );
    }
  }
}

export class ProcessAssertionError extends Error {
  constructor(message: string) {
    super(message);
    this.name = 'ProcessAssertionError';
  }
}
