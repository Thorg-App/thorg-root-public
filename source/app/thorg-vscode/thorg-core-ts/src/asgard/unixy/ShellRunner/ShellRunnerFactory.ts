import { OutFactory } from '@thorg/core-shared';
import { ProcessStarter } from '../../../core/util/process/ProcessStarter';
import { ShellRunner } from './ShellRunner';
import { ShellRunnerImpl } from './ShellRunnerImpl';

/**
 * Factory for creating ShellRunner instances.
 */
export class ShellRunnerFactory {
  private readonly processStarter: ProcessStarter;
  private readonly outFactory: OutFactory;

  constructor(processStarter: ProcessStarter, outFactory: OutFactory) {
    this.processStarter = processStarter;
    this.outFactory = outFactory;
  }

  create(): ShellRunner {
    return new ShellRunnerImpl(this.processStarter, this.outFactory);
  }
}
