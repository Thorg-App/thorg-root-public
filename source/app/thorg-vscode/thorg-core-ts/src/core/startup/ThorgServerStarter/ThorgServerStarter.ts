import { Out, OutFactory, UserNotifierL0, Val, ValError, ValType, value } from '@thorg/core-shared';
import { NO_TIMEOUT, ProcessStarter, ProcessStarterOptions } from '../../util';
import { ThorgServerStarterOptions } from './ThorgServerStarterOptions';
import { ThorgServerStarterError } from './ThorgServerStarterError';
import { ThorgServerJavaOptionsFormatter } from './ThorgServerJavaOptionsFormatter';
import { ThorgServerStarterVerifier } from './ThorgServerStarterVerifier';
import { ThorgServerStarterErrorMessages } from './ThorgServerStarterErrorMessages';
import { ThorgServerProcess } from './ThorgServerProcess';
import { AbsoluteFilePath } from '../../file';

/**
 * Responsible for starting and managing the lifecycle of the Thorg Server JAR process.
 *
 * This class handles:
 * - Starting the server with configurable Java options
 * - Managing the server process lifecycle
 * - Providing hooks for process output and exit events
 * - Graceful shutdown requests via SIGTERM
 *
 * The server is started as a child process with configurable:
 * - Initial and maximum heap sizes
 * - Additional JVM options
 * - Environment variables
 * - Output handlers
 *
 * @example
 * ```typescript
 * const starter = new ThorgServerStarter(outFactory);
 * const process = await starter.start({
 *   jarPath: '/path/to/thorg-server.jar',
 *   workspacePath: '/path/to/workspace',
 *   maxHeapMemoryMB: 512
 * });
 * // ... use the server ...
 * await starter.requestToStop(); // graceful shutdown request
 * ```
 */
export class ThorgServerStarter {
  private readonly out: Out;
  private thorgServerProcess: ThorgServerProcess | null = null;
  private userNotifier: UserNotifierL0;
  private javaOptionsFormatter: ThorgServerJavaOptionsFormatter;
  private starterVerifier: ThorgServerStarterVerifier;
  private isStarting: boolean = false;
  private readonly processStarter: ProcessStarter;
  private readonly outFactory: OutFactory;

  /**
   * Constructs a new ThorgServerStarter instance.
   * @param outFactory - The factory to create structured logger instances.
   * @param userNotifier - interface to notify user directly.
   * @param processStarter - The process starter to use for spawning processes.
   */
  constructor(outFactory: OutFactory, userNotifier: UserNotifierL0, processStarter: ProcessStarter) {
    this.outFactory = outFactory;
    this.out = outFactory.getOutForClass("ThorgServerStarter");
    this.userNotifier = userNotifier;
    this.javaOptionsFormatter = new ThorgServerJavaOptionsFormatter(outFactory);
    this.starterVerifier = new ThorgServerStarterVerifier();
    this.processStarter = processStarter;
  }

  /**
   * Starts the Thorg Server JAR as a child process.
   *
   * This method performs several validation and setup steps:
   * 1. Validates mandatory options (jarPath, workspacePath)
   * 2. Verifies the JAR file exists and is accessible
   * 3. Verifies the workspace path exists and is a directory
   * 4. Configures and spawns the Java process
   * 5. Sets up process monitoring and event handling
   *
   * The process is started with:
   * - Configured heap settings (-Xms, -Xmx)
   * - Additional JVM options if specified
   * - Environment variables (merged with current process env)
   * - Proper stream handling and event monitoring
   *
   * @param options - Configuration for starting the server.
   * @returns A Promise that resolves with the spawned `ChildProcess` when the process
   *          has been successfully started (confirmed by the 'spawn' event), or rejects
   *          if there's an error during setup or process startup.
   * @throws {ThorgServerStarterError} In cases of:
   *         - Missing mandatory options
   *         - JAR file not found or not accessible
   *         - Workspace path issues
   *         - Process spawn failures
   *         - Process startup errors
   */
  public async start(options: ThorgServerStarterOptions): Promise<ThorgServerProcess> {
    this.out.infoNoWaiting(
      'attempting_to_start_thorg_server_using_process_starter',
      new Val(options, ValType.OBJ_USER_SPECIFIC, 'ThorgServerStarterOptions')
    );

    this.verifyProcessIsNotRunning();
    this.isStarting = true;

    this.starterVerifier.verifyJarPathIsPresent(options);
    this.starterVerifier.verifyWorkspacePathIsPresent(options);
    await this.starterVerifier.verifyJarFileExists(options);
    await this.starterVerifier.verifyWorkspacePathExists(options);

    const additionalEnvVariables: NodeJS.ProcessEnv = {
      // [MICRONAUT_SERVER_PORT](thorg://notes/bqn3771em4qbh2zln3o5se7)
      //
      // @AnchorPoint("anchor_point.GscwoPD50NNOCr04RGwsEyFH.E")
      // Port -1 tells Micronaut to request OS-assigned dynamic port
      MICRONAUT_SERVER_PORT: '-1',
    };

    const processStarterOpts: ProcessStarterOptions = {
      executable: options.javaExecutablePath?.path || 'java',
      args: this.javaOptionsFormatter.formatOptions(options),
      cwd: new AbsoluteFilePath(options.thorgBackendConfig.startup.workspacePath),
      env: { ...process.env, ...additionalEnvVariables },
      shell: false,
      callbacks: this.prepareProcessCallbacks(options),
      processTimeout: NO_TIMEOUT,
    };

    try {
      // Assign once successfully started
      this.thorgServerProcess = new ThorgServerProcess(
        // Offload the actual start to java agnostic process starter utility.
        await this.processStarter.start(processStarterOpts),
        this.outFactory
      );

      return this.thorgServerProcess;
    } catch (spawnError: unknown) {
      // This catches immediate errors from processStarter.start()
      // (e.g., ProcessError from DefaultProcessStarter)
      this.thorgServerProcess = null; // Ensure it's null on failure

      throw ErrorFactory.spawnFailedError(spawnError, processStarterOpts);
    } finally {
      this.isStarting = false;
    }
  }

  private prepareProcessCallbacks(options: ThorgServerStarterOptions) {
    return {
      onStdOut: (data: string) => {
        this.out.infoNoWaiting('stdout_from_thorg_server', value(data, ValType.THORG_SERVER_STDOUT));
      },
      onStdErr: (data: string) => {
        this.out.infoNoWaiting('stderr_from_thorg_server', value(data, ValType.THORG_SERVER_STDERR));
      },
      onExit: (code: number | null, signal: NodeJS.Signals | null) => {
        const exitedProcessPid = this.thorgServerProcess?.pid; // Capture PID before potentially nulling
        this.out.infoNoWaiting(
          'thorg_server_process_exited_event',
          new Val(code, ValType.EXIT_CODE, 'exitCode'),
          new Val(signal, ValType.PROCESS_SIGNAL, 'signal'),
          new Val(exitedProcessPid, ValType.PROCESS_ID, 'pid')
        );

        if (options.onServerExit) {
          options.onServerExit(code, signal);
        }

        // Nullify the process reference only if it's the one that exited
        if (this.thorgServerProcess && this.thorgServerProcess.pid === exitedProcessPid) {
          this.thorgServerProcess = null;
        }
      },
      onSpawnError: (err: Error) => {
        // This callback handles errors from an already created child_process object
        // (e.g., ENOENT not caught by execa promise)
        // It might be called even if this.thorgServerProcess is not yet fully assigned
        // if error is very early.

        // PID might be undefined if error is very early
        const errorPid = this.thorgServerProcess?.pid;

        this.out.errorNoWaiting(
          ThorgServerStarterErrorMessages.PROCESS_EMITTED_ERROR,
          new Val(errorPid, ValType.PROCESS_ID, 'pid'),
          new ValError(err)
        );

        // If the error is for the current process, nullify it.
        if (this.thorgServerProcess && this.thorgServerProcess.pid === errorPid) {
          this.thorgServerProcess = null;
        }

        this.userNotifier.showErrorMessageWithValues(
          ThorgServerStarterErrorMessages.PROCESS_EMITTED_ERROR,
          new Val(errorPid, ValType.PROCESS_ID, 'pid'),
          new ValError(err)
        );
      },
    };
  }

  private verifyProcessIsNotRunning() {
    // Check if already running
    if (this.isProcessRunning() || this.isStarting) {
      throw new ThorgServerStarterError({
        message: ThorgServerStarterErrorMessages.ALREADY_RUNNING,
        values: this.thorgServerProcess?.pid
          ? [new Val(this.thorgServerProcess.pid, ValType.PROCESS_ID, 'existingPid')]
          : [],
      });
    }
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
    if (!this.thorgServerProcess) {
      return false;
    }

    return this.thorgServerProcess.isProcessRunning();
  }
}

class ErrorFactory {
  static spawnFailedError(spawnError: any, starterOptions: ProcessStarterOptions) {
    return new ThorgServerStarterError({
      message: ThorgServerStarterErrorMessages.SPAWN_FAILED_IMMEDIATE,
      cause: spawnError instanceof Error ? spawnError : new Error(String(spawnError)),
      values: [
        new Val(starterOptions.executable, ValType.JAVA_COMMAND, 'javaCommand'),
        new Val(starterOptions.args, ValType.JVM_ARGUMENTS, 'javaArgs'),
      ],
    });
  }
}
