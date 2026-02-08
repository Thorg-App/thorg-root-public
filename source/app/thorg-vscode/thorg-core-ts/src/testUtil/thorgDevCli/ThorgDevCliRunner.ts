import { Out, OutFactory, Val, ValType, ValError } from '@thorg/core-shared';
import { ProcessStarter, ProcessStarterOptions, NO_TIMEOUT } from '../../core/util/process';
import { TestPathFinder } from '../path/TestPathFinder';
import { ThorgDevCliRunOptions } from './ThorgDevCliRunOptions';
import { ThorgDevCliResult } from './ThorgDevCliResult';
import { AbsoluteFilePath } from '../../core/file/path/AbsoluteFilePath';
import { ThorgDevCliError } from './exception/ThorgDevCliError';
import { DevCliCacher } from './DevCliCacher';
import { JavaDiagnostics } from './JavaDiagnostics';
import { FileError } from '../../core/file/exception/FileError';

export class ThorgDevCliRunner {
  private readonly out: Out;
  private readonly processStarter: ProcessStarter;
  private readonly pathFinder: TestPathFinder;
  private readonly devCliCacher: DevCliCacher;
  private readonly javaDiagnostics: JavaDiagnostics;

  constructor(
    processStarter: ProcessStarter,
    devCliCacher: DevCliCacher,
    outFactory: OutFactory,
    pathFinder: TestPathFinder,
    javaDiagnostics: JavaDiagnostics
  ) {
    this.devCliCacher = devCliCacher;
    this.processStarter = processStarter;
    this.out = outFactory.getOutForClass('ThorgDevCliRunner');
    this.pathFinder = pathFinder;
    this.javaDiagnostics = javaDiagnostics;
    this.out.infoNoWaiting('ThorgDevCliRunner_initialized');
  }

  /**
   * Runs the ThorgDevCli JAR with the specified arguments.
   *
   * @param options Configuration options for the run.
   *
   * @returns A Promise resolving to a ThorgDevCliResult.
   */
  public async run(options: ThorgDevCliRunOptions): Promise<ThorgDevCliResult> {
    const thorgDevCliJarPath: AbsoluteFilePath = await this.devCliCacher.thorgDevCliJarPathCached();

    // Verify JAR file exists with clear error message
    await this.verifyJarFileAsync(thorgDevCliJarPath);

    // Validate Java executable path is provided
    if (!options.javaExecutablePath) {
      throw new ThorgDevCliError({
        message:
          'javaExecutablePath is required. Please ensure JAVA_21_HOME environment variable is set and passed via options.javaExecutablePath',
      });
    }

    // Validate Java executable exists and is accessible
    await this.validateJavaExecutableAsync(options.javaExecutablePath);

    const javaExecutable = options.javaExecutablePath.path;
    const javaProcessArgs: string[] = [
      '-cp',
      thorgDevCliJarPath.path,
      options.mainClassNameFullyResolved,
      ...options.cliArgs,
    ];

    const fullCommandForLog = `${javaExecutable} ${javaProcessArgs.join(' ')}`;
    this.out.infoNoWaiting(
      'attempting_to_run_thorg_dev_cli',
      new Val(fullCommandForLog, ValType.DEV_FULL_CMD, 'command'),
      new Val(javaExecutable, ValType.JAVA_COMMAND, 'executable'),
      new Val(javaProcessArgs, ValType.ARR_USER_SPECIFIC, 'args'),
      new Val(options.cwd?.path, ValType.PATH_STR, 'cwd')
    );

    let collectedStdout = '';
    let collectedStderr = '';
    let exitInfo: { code: number | null; signal: NodeJS.Signals | null } = { code: null, signal: null };

    const processStarterOpts: ProcessStarterOptions = {
      executable: javaExecutable,
      args: javaProcessArgs,
      cwd: options.cwd,
      env: { ...process.env, ...options.env },
      shell: false,
      callbacks: {
        onStdOut: (data: string) => {
          collectedStdout += data;
          options.onStdOut?.(data);
        },
        onStdErr: (data: string) => {
          collectedStderr += data;
          options.onStdErr?.(data);
        },
        onExit: (code: number | null, signal: NodeJS.Signals | null) => {
          exitInfo = { code, signal };
          this.out.infoNoWaiting(
            'thorg_dev_cli_process_exited_event',
            new Val(code, ValType.EXIT_CODE, 'exitCode'),
            new Val(signal, ValType.PROCESS_SIGNAL, 'signal')
          );
        },
        onSpawnError: (spawnErr: Error) => {
          this.out.errorNoWaiting('thorg_dev_cli_process_emitted_spawn_error', new ValError(spawnErr));
        },
      },
      processTimeout: options.timeoutMs ?? NO_TIMEOUT,
    };

    try {
      const processInstance = await this.processStarter.start(processStarterOpts);
      // execaResult is of type ExecaReturnValue from 'execa'
      // It resolves even if the process failed (e.g. non-zero exit code),
      // unless `reject: true` was used (which is execa's default).
      // We assume Process.completion will reject on failure or we check execaResult.failed.
      const execaResult = await processInstance.completion;

      const currentExitCode = execaResult.exitCode ?? null;
      const currentSignal = (execaResult.signal as NodeJS.Signals | undefined) ?? null; // execa.signal is string | undefined

      // Check if the execution failed, even if the promise resolved.
      // `execaResult.failed` is true if exit code is non-zero or killed by signal.
      if (execaResult.failed || (currentExitCode !== 0 && currentExitCode !== null) || currentSignal !== null) {
        let failureMessage = `ThorgDevCli command failed.`;
        if (execaResult.timedOut) {
          failureMessage = `ThorgDevCli command timed out. Exit code: ${currentExitCode}, Signal: ${currentSignal}.`;
        } else if (currentSignal) {
          failureMessage = `ThorgDevCli command terminated by signal: ${currentSignal}. Exit code: ${currentExitCode}.`;
        } else if (currentExitCode !== 0 && currentExitCode !== null) {
          failureMessage = `ThorgDevCli command failed with exit code: ${currentExitCode}.`;
        } else if (execaResult.isCanceled) {
          failureMessage = `ThorgDevCli command was canceled. Exit code: ${currentExitCode}, Signal: ${currentSignal}.`;
        } else if (execaResult.failed) {
          // General fallback if 'failed' is true
          failureMessage = `ThorgDevCli command failed. Exit code: ${currentExitCode}, Signal: ${currentSignal}.`;
        }

        throw new ThorgDevCliError({
          message: failureMessage,
          // If execaResult itself is an Error instance (e.g., from a custom Process implementation), use it as cause.
          // Standard ExecaReturnValue is not an Error.
          cause: execaResult instanceof Error ? execaResult : undefined,
          stdout: String(execaResult.stdout || ''),
          stderr: String(execaResult.stderr || ''),
          exitCode: currentExitCode,
          signal: currentSignal,
          command: execaResult.command,
          commandArgs: javaProcessArgs, // execaResult (ReturnValue) doesn't have 'args'. Use our prepared args.
        });
      }

      // If we reach here, it's a success (exitCode 0, no signal, not failed)
      this.out.infoNoWaiting(
        'thorg_dev_cli_execution_successful',
        new Val(execaResult.exitCode, ValType.EXIT_CODE, 'exitCode'),
        new Val(execaResult.command, ValType.JAVA_COMMAND, 'command')
      );

      return {
        stdout: String(execaResult.stdout || ''),
        stderr: String(execaResult.stderr || ''),
        exitCode: execaResult.exitCode ?? null, // Should be 0 here
        signal: currentSignal, // Should be null here
        isSuccess: true,
        command: execaResult.command,
        commandArgs: javaProcessArgs,
        // error: undefined, // No error on success path
      };
    } catch (err: unknown) {
      // Re-throw ThorgDevCliError directly (already has diagnostics from the failure path above)
      if (err instanceof ThorgDevCliError) {
        // Capture diagnostics for command failures to help troubleshoot
        await this.logDiagnosticsOnFailure(options.javaExecutablePath);
        throw err;
      }

      // This 'err' is typically an ExecaError if 'completion' promise rejected
      const typedErr = err as { shortMessage?: string; message?: string; exitCode?: number; signal?: string; command?: string; args?: string[]; stdout?: string; stderr?: string };
      const errorMessage =
        typedErr.shortMessage || typedErr.message || 'ThorgDevCli command execution failed due to an error.';
      const errExitCode = typeof typedErr.exitCode === 'number' ? typedErr.exitCode : (exitInfo.code ?? null);
      const errSignal = (typedErr.signal as NodeJS.Signals | undefined) ?? exitInfo.signal ?? null;
      const errCommand = typedErr.command ?? fullCommandForLog;
      const errArgs = typedErr.args ?? javaProcessArgs;

      this.out.errorNoWaiting(
        'thorg_dev_cli_execution_failed_in_catch',
        new Val(errorMessage, ValType.USER_INFO_MESSAGE, 'errorMessage'),
        new Val(errExitCode, ValType.EXIT_CODE, 'exitCode'),
        new Val(errSignal, ValType.PROCESS_SIGNAL, 'signal'),
        new Val(errCommand, ValType.JAVA_COMMAND, 'command'),
        new ValError(err instanceof Error ? err : new Error(String(err)))
      );

      // Capture diagnostics for troubleshooting
      await this.logDiagnosticsOnFailure(options.javaExecutablePath);

      throw new ThorgDevCliError({
        message: errorMessage,
        cause: err instanceof Error ? err : new Error(String(err)),
        stdout: typeof typedErr.stdout === 'string' ? typedErr.stdout : collectedStdout,
        stderr: typeof typedErr.stderr === 'string' ? typedErr.stderr : collectedStderr,
        exitCode: errExitCode,
        signal: errSignal,
        command: errCommand,
        commandArgs: errArgs,
      });
    }
  }

  /**
   * Verifies the JAR file exists with a clear error message.
   */
  private async verifyJarFileAsync(jarPath: AbsoluteFilePath): Promise<void> {
    try {
      await jarPath.verifyIsFileAsync();
    } catch (err: unknown) {
      if (err instanceof FileError) {
        throw new ThorgDevCliError({
          message: `ThorgDevCli JAR file not found or not accessible. Expected JAR at path=[${jarPath.path}]. Please ensure the JAR has been built and is available.`,
          cause: err,
        });
      }
      throw err;
    }
  }

  /**
   * Validates the Java executable exists and is accessible.
   */
  private async validateJavaExecutableAsync(javaPath: AbsoluteFilePath): Promise<void> {
    const validationResult = await this.javaDiagnostics.validateJavaExecutableAsync(javaPath);
    if (!validationResult.isValid) {
      throw new ThorgDevCliError({
        message: `Java executable validation failed: ${validationResult.errorMessage}`,
      });
    }
  }

  /**
   * Logs diagnostic information when a command fails.
   *
   * Captures Java version and other environment info for troubleshooting.
   */
  private async logDiagnosticsOnFailure(javaPath: AbsoluteFilePath): Promise<void> {
    try {
      const diagnostics = await this.javaDiagnostics.gatherDiagnosticsAsync(javaPath);
      this.out.warnNoWaiting(
        'thorg_dev_cli_failure_diagnostics',
        new Val(diagnostics, ValType.USER_INFO_MESSAGE, 'diagnostics')
      );
    } catch (diagErr: unknown) {
      // Don't let diagnostics gathering failure mask the original error
      this.out.warnNoWaiting(
        'thorg_dev_cli_diagnostics_capture_failed',
        new ValError(diagErr instanceof Error ? diagErr : new Error(String(diagErr)))
      );
    }
  }
}
