import {
  Out,
  OutFactory,
  RecordVisitEventByPathRequest,
  ThorgClientProvider,
  Val,
  ValError,
  ValType,
  VisitAction,
} from '@thorg/core-shared';
import { FocusNoteChangeHandler } from './FocusNoteChangeHandler';

export class FocusNoteChangeHandlerSendToServer implements FocusNoteChangeHandler {
  readonly handlerName: string = 'FocusNoteChangeHandlerSendToServer';
  private readonly out: Out;
  private lastNotifiedNotePath: string | null = null;

  constructor(
    private readonly thorgClientProvider: ThorgClientProvider,
    private readonly outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('FocusNoteChangeHandlerSendToServer');
  }

  dispose(): void | Promise<void> {}

  async handleFocusChange(notePath: string | null): Promise<void> {
    this.out.debugNoWaiting('handleFocusChange', new Val(notePath, ValType.FILE_PATH, 'note_path'));

    if (notePath === null) {
      if (this.lastNotifiedNotePath !== null) {
        // This is flow is relevant when user switches to view like "Settings" from a note.
        this.sendVisitEventToServerNoWaiting(this.lastNotifiedNotePath, VisitAction.UNFOCUS);
        this.lastNotifiedNotePath = null;
      }
    } else {
      this.sendVisitEventToServerNoWaiting(notePath, VisitAction.FOCUS);
      this.lastNotifiedNotePath = notePath;
    }
  }

  private sendVisitEventToServerNoWaiting(notePath: string, action: VisitAction) {
    // Record FOCUS event to server without waiting for response
    this.sendVisitEventToServer(notePath, action).catch((serverError) => {
      // Log server error but don't interrupt webview functionality
      this.out.errorNoWaiting('Failed to record FOCUS event to server', new ValError(serverError));
    });
  }

  private async sendVisitEventToServer(notePath: string, action: VisitAction) {
    const request: RecordVisitEventByPathRequest = {
      notePath: notePath,
      action: action,
      timestampMillisSinceEpoch: Date.now(),
    };

    // If event timestamp becomes stale (not the latest one) by the time its sent
    // it will be disregarded by the server.
    // See: [Early Termination: Ignore Events with older Timestamps](thorg://notes/a11swxd8lk1c0kyjbssg26r)
    const client = await this.thorgClientProvider.getClient();
    await client.enqueueVisitEventByNotePath(request);
  }
}
