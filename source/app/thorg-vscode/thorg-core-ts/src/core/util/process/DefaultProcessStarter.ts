import { execa } from 'execa';
import type { Options, ResultPromise } from 'execa';
import { Out, OutFactory, Val, ValType, ValError } from '@thorg/core-shared';
import { Process } from './Process';
import { ProcessStarter } from './ProcessStarter';
import { ProcessCallbacks, ProcessStarterOptions } from './ProcessStarterOptions';
import { DefaultProcess } from './DefaultProcess';
import { ProcessError } from './ProcessError';
import { ProcessErrorMessages } from './ProcessErrorMessages';

/** Meant to work across desktop platforms (MAC/LINUX/WINDOWS) */
export class DefaultProcessStarter implements ProcessStarter {
  private readonly out: Out;
  private readonly outFactory: OutFactory;

  constructor(outFactory: OutFactory) {
    this.out = outFactory.getOutForClass("DefaultProcessStarter");
    this.outFactory = outFactory;
  }

  async start(options: ProcessStarterOptions): Promise<Process> {
    this.out.infoNoWaiting(
      'attempting_to_start_process',
      new Val(options.executable, ValType.PATH_STR, 'executable'),
      new Val(options.args, ValType.ARR_USER_SPECIFIC, 'args')
    );

    const stdio: Options['stdio'] = [
      'pipe', // stdin
      options.callbacks.onStdOut ? 'pipe' : 'ignore', // stdout
      options.callbacks.onStdErr ? 'pipe' : 'ignore', // stderr
    ];

    const execaOpts: Options = {
      cwd: options.cwd?.path,
      // Use {...process.env} instead of process.env to create a defensive copy.
      env: options.env ? { ...process.env, ...options.env } : { ...process.env },
      shell: options.shell || false,
      timeout: options.processTimeout || 0,
      stdio: stdio,
    };

    try {
      const childProcess: ResultPromise = execa(options.executable, options.args, execaOpts);
      this.setupEventListeners(childProcess, options.callbacks);

      this.out.infoNoWaiting(
        'process_spawn_initiated',
        new Val(options.executable, ValType.PATH_STR, 'executable'),
        new Val(childProcess.pid, ValType.PROCESS_ID)
      );

      return new DefaultProcess(childProcess, this.outFactory);
    } catch (spawnError: unknown) {
      // This catch block is for immediate errors from the execa() call itself,
      // which is rare if execa is invoked correctly. Most errors (command not found,
      // non-zero exit) are reported by the promise returned by execa.
      this.out.errorNoWaiting(
        ProcessErrorMessages.PROCESS_SPAWN_FAILED,
        new Val(options.executable, ValType.PATH_STR, 'executable'),
        new ValError(spawnError)
      );
      throw new ProcessError({
        message: ProcessErrorMessages.PROCESS_SPAWN_FAILED,
        cause: spawnError instanceof Error ? spawnError : new Error(String(spawnError)),
        values: [
          new Val(options.executable, ValType.PATH_STR, 'executable'),
          new Val(options.args, ValType.ARR_USER_SPECIFIC, 'args'),
        ],
      });
    }
  }

  private setupEventListeners(execaProcess: ResultPromise, callbacks: ProcessCallbacks): void {
    // Helper function to add event listeners with automatic cleanup on process exit
    const add = <T extends (...args: any[]) => void>(emitter: NodeJS.EventEmitter, event: string, handler: T) => {
      emitter.on(event, handler);

      // Auto-cleanup: remove the handler when the process exits to prevent memory leaks
      execaProcess.once('exit', () => emitter.off(event, handler));
    };

    if (callbacks.onStdOut && execaProcess.stdout) {
      add(execaProcess.stdout, 'data', (data: Buffer) => {
        try {
          callbacks.onStdOut!(data.toString());
        } catch (err) {
          this.out.errorNoWaiting(
            'error_in_stdout_handler',
            new Val(execaProcess.pid, ValType.PROCESS_ID),
            new ValError(err)
          );
        }
      });
    }

    if (callbacks.onStdErr && execaProcess.stderr) {
      add(execaProcess.stderr, 'data', (data: Buffer) => {
        try {
          callbacks.onStdErr!(data.toString());
        } catch (err) {
          this.out.errorNoWaiting(
            'error_in_stderr_handler',
            new Val(execaProcess.pid, ValType.PROCESS_ID),
            new ValError(err)
          );
        }
      });
    }

    if (callbacks.onExit) {
      add(execaProcess, 'exit', (code: number | null, signal: NodeJS.Signals | null) => {
        try {
          callbacks.onExit!(code, signal);
        } catch (err) {
          this.out.errorNoWaiting(
            'error_in_exit_handler',
            new Val(execaProcess.pid, ValType.PROCESS_ID),
            new ValError(err)
          );
        }
      });
    }

    if (callbacks.onSpawnError) {
      add(execaProcess, 'error', (error: Error) => {
        try {
          callbacks.onSpawnError!(error);
        } catch (err) {
          this.out.errorNoWaiting(
            'error_in_spawn_error_handler',
            new Val(execaProcess.pid, ValType.PROCESS_ID, 'pid'),
            new ValError(error),
            new ValError(err)
          );
        }
      });
    }
  }
}
