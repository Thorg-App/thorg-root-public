import { ThorgBaseError, ThorgErrorOptions, Val, ValType } from '@thorg/core-shared';

/**
 * Options for constructing a {@link ThorgDevCliError}.
 */
export interface ThorgDevCliErrorOptions extends ThorgErrorOptions {
  /** Standard output from the CLI execution, if available. */
  readonly stdout?: string;
  /** Standard error from the CLI execution, if available. */
  readonly stderr?: string;
  /** The exit code of the CLI process, if available. */
  readonly exitCode?: number | null;
  /** The signal that caused the CLI process to exit, if available. */
  readonly signal?: NodeJS.Signals | null;
  /** The full command string that was attempted. */
  readonly command?: string;
  /** The arguments passed to the executable. */
  readonly commandArgs?: readonly string[];
}

/**
 * Custom error thrown when a ThorgDevCli script fails to run or returns a non-zero exit code.
 */
export class ThorgDevCliError extends ThorgBaseError {
  public readonly stdout?: string;
  public readonly stderr?: string;
  public readonly exitCode?: number | null;
  public readonly signal?: NodeJS.Signals | null;
  public readonly command?: string;
  public readonly commandArgs?: readonly string[];

  constructor(opts: ThorgDevCliErrorOptions) {
    const values: Val[] = [...(opts.values || [])];

    if (opts.command !== undefined) {
      values.push(new Val(opts.command, ValType.JAVA_COMMAND, 'command', 'command'));
    }
    if (opts.commandArgs !== undefined) {
      values.push(new Val(opts.commandArgs, ValType.ARR_USER_SPECIFIC, 'commandArgs', 'commandArgs'));
    }
    if (opts.exitCode !== undefined && opts.exitCode !== null) {
      values.push(new Val(opts.exitCode, ValType.EXIT_CODE, 'exitCode', 'exitCode'));
    }
    if (opts.signal !== undefined && opts.signal !== null) {
      values.push(new Val(opts.signal, ValType.PROCESS_SIGNAL, 'signal', 'signal'));
    }
    // Use THORG_SERVER_STDOUT/STDERR as these are outputs from a Thorg-related CLI tool
    if (opts.stdout !== undefined) {
      values.push(new Val(opts.stdout, ValType.THORG_SERVER_STDOUT, 'stdout', 'stdout'));
    }
    if (opts.stderr !== undefined) {
      values.push(new Val(opts.stderr, ValType.THORG_SERVER_STDERR, 'stderr', 'stderr'));
    }

    super({
      message: opts.message,
      cause: opts.cause,
      values: Object.freeze(values),
    });
    this.name = ThorgDevCliError.name;

    this.stdout = opts.stdout;
    this.stderr = opts.stderr;
    this.exitCode = opts.exitCode;
    this.signal = opts.signal;
    this.command = opts.command;
    this.commandArgs = opts.commandArgs;

    Object.setPrototypeOf(this, ThorgDevCliError.prototype);
  }
}
