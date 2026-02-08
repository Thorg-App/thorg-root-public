import vscode from 'vscode';
import {
  WaiterForKernelToSettle,
  WaitForKernelSettledRequest,
  WaitForKernelSettledResult,
  ThorgClientProvider,
  UserNotifierL0,
  OutFactory,
  Out,
  ValError,
} from '@thorg/core-shared';
import { processSettleResponse, processSettleError } from './processSettleResponse';

/**
 * VSCode implementation of WaiterForKernelToSettle.
 *
 * Shows an indeterminate progress spinner in the notification area while
 * waiting for the kernel to settle. Progress cannot be cancelled.
 */
export class WaiterForKernelToSettleVSC implements WaiterForKernelToSettle {
  private readonly out: Out;

  constructor(
    private readonly thorgClientProvider: ThorgClientProvider,
    private readonly userNotifier: UserNotifierL0,
    outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('WaiterForKernelToSettleVSC');
  }

  async waitForSettle(request: WaitForKernelSettledRequest): Promise<WaitForKernelSettledResult> {
    return vscode.window.withProgress(
      {
        location: vscode.ProgressLocation.Notification,
        title: request.message,
        cancellable: false,
      },
      async () => {
        try {
          const client = await this.thorgClientProvider.getClient();
          const response = await client.awaitSettled({
            timeoutMillis: request.timeoutMillis,
          });

          const processed = processSettleResponse(response, request.message);

          if (processed.notifyUserMessage) {
            this.userNotifier.showErrorMessageRaw(processed.notifyUserMessage);
          }

          return processed.result;
        } catch (error) {
          const processed = processSettleError(error, request.message);
          this.out.errorNoWaiting('Error waiting for kernel to settle', new ValError(error));
          this.userNotifier.showErrorMessageRaw(processed.notifyUserMessage!);
          return processed.result;
        }
      }
    );
  }
}
