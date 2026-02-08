import * as vscode from 'vscode';
import { AsgardProgressExecutor, OperationCancelledError, OutFactory } from '@thorg/core-shared';
import { VSProgressExecutorFactory } from './VSProgressExecutorFactory';

/**
 * Example of how VSCode extension uses the abstraction
 */
export async function exampleProgressMain(outFactory: OutFactory): Promise<void> {
  // Create the appropriate executor for VSCode
  const executor = new VSProgressExecutorFactory(outFactory).createSourceControl();

  try {
    // Pass executor to library function - library doesn't know about VSCode
    const results = await _processDataWithProgressExample(
      [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15],
      async (item) => {
        await new Promise((resolve) => setTimeout(resolve, 1000));
        return item * 2;
      },
      executor
    );

    vscode.window.showInformationMessage(`Processed ${results.length} items`);
  } catch (error) {
    if (error instanceof OperationCancelledError) {
      vscode.window.showWarningMessage('Operation cancelled');
    } else {
      vscode.window.showErrorMessage(`Failed: ${error}`);
    }
  }
}

/**
 * Example of how library code uses the AsgardProgressExecutor
 * This function has no VSCode dependencies
 */
async function _processDataWithProgressExample<T>(
  data: T[],
  processor: (item: T) => Promise<any>,
  progressExecutor: AsgardProgressExecutor
): Promise<any[]> {
  return progressExecutor.execute(
    async (progress) => {
      const results: any[] = [];
      const total = data.length;

      for (let i = 0; i < total; i++) {
        if (progress.isCancelled()) {
          throw new OperationCancelledError();
        }

        const result = await processor(data[i]);
        results.push(result);

        const percentComplete = ((i + 1) / total) * 100;
        progress.report({
          progressOutOf100: percentComplete,
          message: `Processing item ${i + 1} of ${total}...`,
        });
      }

      return results;
    },
    {
      title: 'Processing Data',
      cancellable: true,
    }
  );
}
