import { FocusWindowChangeHandler } from '../../FocusWindowChangeHandler';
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

/**
 * [AutoUnfocus: On Switching Out of Vscode](thorg://notes/fsz1ujy0640oqb68ktl7p4g)
 *
 * Reacts to VSCode window focus changes and sends UNFOCUS/FOCUS events to the server
 * when the entire VSCode window loses or gains focus. This tracks application-level focus
 * changes (switching between VSCode and other applications) as opposed to note-level
 * focus changes within VSCode.
 * */
export class NotifyServerFocusWindowChangeHandler implements FocusWindowChangeHandler {
  private readonly out: Out;

  /** Stores the last event that was sent due to window change
   * (entire VSCode app, not within app). This is used for powering the workaround
   * for [Handle Double Unfocus Vscode Bug](thorg://notes/s9ntftp5lph4n9bq126q33l)*/
  private lastEvent: VisitAction | null = null;

  constructor(
    private readonly thorgClientProvider: ThorgClientProvider,
    private readonly outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('NotifyServerFocusWindowChangeHandler');
  }

  handleWindowFocusChange(notePath: string | null, isFocused: boolean): void {
    if (!notePath) {
      // No note is currently focused on window focus change, skip sending events.
      //
      // IF we switched out of the note within VSCode then we expected the
      // FocusNoteChangeListener/Handler to take care of catching some events,
      // Hence, if by the time that we are switching out of the VSCode Application
      // and do NOT have a note path focused, we do not need to do anything
      // at this handler.
      this.out.debugNoWaiting('Window state changed but no note is currently focused, skipping visit event');

      return;
    }

    if (isFocused) {
      // Check if the last event was already a FOCUS event, this is for workaround of VSCode bug
      // Where duplicate FOCUS event is triggered after idling VSCode.
      // [Handle Double Unfocus Vscode Bug](thorg://notes/s9ntftp5lph4n9bq126q33l)
      if (this.lastEvent === VisitAction.FOCUS) {
        this.out.debugNoWaiting('Ignoring duplicate FOCUS event', new Val(notePath, ValType.FILE_PATH, 'note_path'));
        return;
      }

      // Window gained focus - send FOCUS event
      this.out.debugNoWaiting('VSCode window gained focus, sending FOCUS event', new Val(notePath, ValType.FILE_PATH, 'note_path'));

      this.lastEvent = VisitAction.FOCUS;
      this.sendVisitEventToServerNoWaiting(notePath, VisitAction.FOCUS);
    } else {
      /** [UNFOCUS on VSCode window lost focus](thorg://notes/cpn4jjm5qukgcvfmrg2ytcl)/ap.cpn4jjm5qu */
      this.out.debugNoWaiting('VSCode window lost focus, sending UNFOCUS event', new Val(notePath, ValType.FILE_PATH, 'note_path'));

      this.lastEvent = VisitAction.UNFOCUS;
      this.sendVisitEventToServerNoWaiting(notePath, VisitAction.UNFOCUS);
    }
  }

  private sendVisitEventToServerNoWaiting(notePath: string, action: VisitAction) {
    // Record visit event to server without waiting for response
    this.sendVisitEventToServer(notePath, action).catch((serverError) => {
      // Log server error but don't interrupt other functionality
      this.out.errorNoWaiting(`Failed to record ${action} event to server`, new ValError(serverError));
    });
  }

  private async sendVisitEventToServer(notePath: string, action: VisitAction) {
    const request: RecordVisitEventByPathRequest = {
      notePath: notePath,
      action: action,
      timestampMillisSinceEpoch: Date.now(),
    };

    // If it takes us longer to take get the client and event timestamp gets stale by the
    // time its sent it the stale event wil be ignored by the server.
    // See [Early Termination: Ignore Events with older Timestamps](thorg://notes/a11swxd8lk1c0kyjbssg26r)
    const client = await this.thorgClientProvider.getClient();
    await client.enqueueVisitEventByNotePath(request);
  }
}
