import {
  AsgardProgressExecutor,
  AsgardProgressOptions,
  AsgardProgressReporter,
  OperationCancelledError,
  OutFactory,
} from '@thorg/core-shared';
import vscode from 'vscode';
import { VSCodeProgressReporter } from './VSCodeProgressReporter';

/**
 * VSCode implementation of AsgardProgressExecutor
 *
 * This wraps VSCode's withProgress API to provide a VSCode-agnostic interface.
 *
 * Progress UI lifecycle:
 * - **Shows**: Automatically when execute() is called and the async operation starts
 * - **Updates**: Via progress.report() calls during execution
 * - **Hides**: Automatically when the Promise resolves, rejects, or is cancelled
 *
 * The UI is fully managed by VSCode - no manual show/hide needed.
 */
export class VSCodeProgressExecutor implements AsgardProgressExecutor {
  constructor(
    private readonly location: vscode.ProgressLocation = vscode.ProgressLocation.Notification,
    private readonly outFactory: OutFactory
  ) {}

  /**
   * Execute operation with VSCode progress UI
   */
  async execute<T>(
    operation: (progress: AsgardProgressReporter) => Promise<T>,
    options: AsgardProgressOptions = {}
  ): Promise<T> {
    const { title = '', cancellable = false } = options;

    // This is the key wrapping - we wrap vscode.window.withProgress
    return vscode.window.withProgress(
      {
        location: this.location,
        title,
        cancellable,
      },
      async (vscodeProgress, token) => {
        const reporter = new VSCodeProgressReporter(this.outFactory, vscodeProgress, token);

        try {
          const result = await operation(reporter);
          return result;
        } catch (error) {
          if (reporter.isCancelled()) {
            throw new OperationCancelledError();
          }
          throw error;
        } finally {
          reporter.dispose();
        }
      }
    );
  }
}
