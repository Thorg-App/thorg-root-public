import * as vscode from 'vscode';
import {
  VisitAction,
  RecordVisitEventByPathRequest,
  Out,
  ValError,
  Val,
  ValType,
  ThorgCoreSharedConstants,
  throttleDiscardingAsync,
  ThrottleResult,
  ThorgClientProvider,
  OutFactory,
} from '@thorg/core-shared';

export interface ActiveEditorInteractionEventHandler {
  handleInteraction(textEditor: vscode.TextEditor): Promise<void>;
}

/**
 * Handler that gets invoked when the user is interacting with an active editor.
 * This handler is not going to know if it's a note but will send focus anyway,
 * server will determine what to do with it.
 *
 * This handlers job is to keep sending FOCUS event to thorg server so that
 * it knows to not UNFOCUS too soon. Also, we will throttle the interaction
 * events so we do not spam the server.
 *
 * The server will determine if the file path corresponds to a note and process
 * it if needed. The client does not validate whether it's a note.
 *
 * ### Related
 * - [Auto Unfocus Due to Idle](thorg://notes/bryp9465unrmr1qe2pyfv3r)
 * */
export class ThorgActiveEditorInteractionEventHandler implements ActiveEditorInteractionEventHandler {
  private readonly out: Out;
  private readonly throttledInteractionHandler: (editor: vscode.TextEditor) => Promise<ThrottleResult<void>>;

  constructor(
    private readonly thorgClientProvider: ThorgClientProvider,
    private readonly outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('ThorgActiveEditorInteractionEventHandler');

    /**
     * This for throttling to avoid every move in the editor sending events to server in
     * a spammy high-frequency way.
     *
     * More on this in [Throttle events that stop AutoUnfocus due to Idle](thorg://notes/p843ljzmai94blkkcnwoylu) */
    this.throttledInteractionHandler = throttleDiscardingAsync(
      (editor: vscode.TextEditor) => this.handleInteractionRawImpl(editor),
      {
        intervalMs: ThorgCoreSharedConstants.INTERACTION_THROTTLE_INTERVAL_MILLIS,
      }
    );
  }

  async handleInteraction(editor: vscode.TextEditor): Promise<void> {
    await this.throttledInteractionHandler(editor);
  }

  private async handleInteractionRawImpl(editor: vscode.TextEditor) {
    let path: string | null = null;

    try {
      // Grab the now timestamp at beginning of interaction handling to be closer to
      // the actual interaction time.
      const now = Date.now();

      path = editor.document.uri.fsPath;

      // Send the path directly to the server - let the server determine if it's a note
      // and handle processing if needed. No client-side validation required.
      this.sendFocusEventToServerNoWaiting(path, now);
    } catch (error) {
      const values: Val[] = [];
      values.push(new ValError(error));

      if (path !== null) {
        values.push(new Val(path, ValType.FILE_PATH, 'file_path'));
      }

      this.out.errorNoWaiting('Error handling interaction event', ...values);
    }
  }

  private sendFocusEventToServerNoWaiting(path: string, now: number): void {
    this.sendFocusEventToServer(path, now)
      .then(() => {
        this.out.debugNoWaiting(
          'Sent FOCUS event for note interaction',
          new Val(path, ValType.FILE_PATH)
        );
      })
      .catch((serverError) => {
        this.out.errorNoWaiting(
          'Failed to record FOCUS event to server',
          new Val(path, ValType.FILE_PATH),
          new ValError(serverError)
        );
      });
  }

  private async sendFocusEventToServer(notePath: string, now: number): Promise<void> {
    const request: RecordVisitEventByPathRequest = {
      notePath: notePath,
      action: VisitAction.FOCUS,
      timestampMillisSinceEpoch: now,
    };

    // We will await on the client, since even if it takes longer for event to happen,
    // and if waiting for client makes the event go stale, it's not an issue if we
    // send such an event with stale timestamps to server as it will be
    // ignored in such case.
    // See [Early Termination: Ignore Events with older Timestamps](thorg://notes/a11swxd8lk1c0kyjbssg26r)
    const client = await this.thorgClientProvider.getClient();
    await client.enqueueVisitEventByNotePath(request);
  }
}
