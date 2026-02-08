import { OutFactory, Val, ValType, Out } from '@thorg/core-shared';
import { ThorgServerStarterError } from './ThorgServerStarterError';
import { ThorgServerStarterErrorMessages } from './ThorgServerStarterErrorMessages';
import { Process } from '../../util/process';

/** Represents thorg server process that has been started
 *  (could be in a stopped state already). */
export class ThorgServerProcess {
  private out: Out;
  private _process: Process | null;

  constructor(thorgServerProcess: Process, outFactory: OutFactory) {
    this._process = thorgServerProcess;
    this.out = outFactory.getOutForClass("ThorgServerProcess");
  }

  get process(): Process | null {
    return this._process;
  }

  get pid(): number | undefined {
    return this._process?.pid;
  }

  /**
   * Checks if the server process is currently running.
   *
   * A process is considered running if:
   * - The process reference exists (this.thorgServerProcess is not null)
   * - The process has not exited (exitCode is null)
   * - The process has not been killed
   *
   * @returns True if the process is running, false otherwise.
   */
  public isProcessRunning(): boolean {
    if (!this._process) {
      return false;
    }

    return this._process.isProcessRunning();
  }

  /**
   * Requests the running Thorg server process to stop gracefully.
   *
   * This method sends a SIGTERM signal to the running process via Process.requestToStop().
   * It does not wait for the process to exit or perform any escalation to SIGKILL.
   * The avoidance of SIGKILL escalation is due to
   * 1) cross-platform difficulties that come up, regarding SIGKILL,
   * 2) our aim to use HTTP shutdown call and let server shutdown itself.
   *
   * The actual process termination will be handled by the onExit callback configured during start().
   *
   * The method is safe to call multiple times and handles cases where:
   * - No process is running
   * - Process has already exited
   * - Process was killed externally
   *
   * @returns A Promise that:
   *          - Resolves immediately if no process is running or already exited
   *          - Resolves after sending the stop request
   *          - Rejects if an error occurs during the stop request
   */
  public async requestToStop(): Promise<void> {
    const processToStop = this._process;

    if (!processToStop || !processToStop.pid) {
      this.out.infoNoWaiting('thorg_server_process_not_running_or_no_pid_to_stop');
      if (this._process === processToStop) {
        this._process = null;
      }
      return;
    }

    const pidToStop = processToStop.pid;

    if (processToStop.exitCode !== null || processToStop.killed) {
      this.out.infoNoWaiting(
        'thorg_server_process_already_exited_or_killed',
        new Val(pidToStop, ValType.PROCESS_ID, 'pid'),
        new Val(processToStop.exitCode, ValType.EXIT_CODE, 'exitCode'),
        new Val(processToStop.killed, ValType.BOOLEAN, 'killed')
      );
      if (this._process === processToStop) {
        this._process = null;
      }
      return;
    }

    this.out.infoNoWaiting('requesting_thorg_server_to_stop', new Val(pidToStop, ValType.PROCESS_ID, 'pid'));

    try {
      await processToStop.requestToStop();
      this.out.infoNoWaiting('graceful_stop_request_sent_to_process', new Val(pidToStop, ValType.PROCESS_ID, 'pid'));
    } catch (err: unknown) {
      throw new ThorgServerStarterError({
        message: ThorgServerStarterErrorMessages.STOP_PROCESS_ERROR,
        cause: err instanceof Error ? err : new Error(String(err)),
        values: [new Val(pidToStop, ValType.PROCESS_ID, 'pid')],
      });
    }
  }
}
