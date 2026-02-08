import { Out, OutFactory } from '@thorg/core-shared';
import { ProcessStarter } from '../../../core/util/process/ProcessStarter';
import { ProcessStarterOptions, NO_TIMEOUT } from '../../../core/util/process/ProcessStarterOptions';
import { ShellRunner } from './ShellRunner';
import { ShellResult } from './ShellResult';
import type { ExecaError } from 'execa';

/**
 * Implementation of ShellRunner using ProcessStarter.
 */
export class ShellRunnerImpl implements ShellRunner {
  private readonly out: Out;
  private readonly processStarter: ProcessStarter;

  constructor(processStarter: ProcessStarter, outFactory: OutFactory) {
    this.processStarter = processStarter;
    this.out = outFactory.getOutForClass("ShellRunnerImpl");
  }

  async runSimple(command: string, args: string[]): Promise<ShellResult> {
    let stdout = '';
    let stderr = '';

    const options: ProcessStarterOptions = {
      executable: command,
      args: args,
      processTimeout: NO_TIMEOUT,
      callbacks: {
        onStdOut: (data: string) => {
          stdout += data;
        },
        onStdErr: (data: string) => {
          stderr += data;
        },
      },
    };

    const process = await this.processStarter.start(options);

    try {
      const result = await process.completion;
      return new ShellResult(result.exitCode ?? 0, stdout, stderr);
    } catch (error) {
      const execaError = error as ExecaError;
      return new ShellResult(execaError.exitCode ?? -1, stdout, stderr);
    }
  }
}
