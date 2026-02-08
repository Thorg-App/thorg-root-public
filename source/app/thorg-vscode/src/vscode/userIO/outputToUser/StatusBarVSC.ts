import * as vscode from 'vscode';
import { Out, OutFactory, StatusBar } from '@thorg/core-shared';

export class StatusBarVSC implements StatusBar {
  private readonly statusBarItem: vscode.StatusBarItem;
  private readonly out: Out;
  private autoHideTimer: NodeJS.Timeout | null = null;
  private readonly autoHideDelayMs: number = StatusBar.Constants.DEFAULT_AUTO_HIDE_MILLIS;

  constructor(outFactory: OutFactory) {
    this.out = outFactory.getOutForClass('StatusBarVSC');

    this.statusBarItem = vscode.window.createStatusBarItem(vscode.StatusBarAlignment.Left, 100);
  }

  hideStatusBarMessage(): void {
    this.clearAutoHideTimer();
    this.statusBarItem.hide();
  }

  showStatusBarMessage(message: string): void {
    this.clearAutoHideTimer();

    this.statusBarItem.text = message;
    this.statusBarItem.show();

    // Status bar is low priority, don't want to await on logging
    // once we have logging that is more offloaded instead of writing
    // to a file directly, we can revisit this.
    //
    // noinspection ES6MissingAwait
    this.out.infoNoWaiting(`Showed status bar message=[${message}]`);

    this.setupAutoHideTimer();
  }

  dispose(): void {
    this.clearAutoHideTimer();
    this.statusBarItem.dispose();
  }

  private clearAutoHideTimer(): void {
    if (this.autoHideTimer) {
      clearTimeout(this.autoHideTimer);
      this.autoHideTimer = null;
    }
  }

  /**
   * Sets up a timer to automatically hide the status bar message after autoHideDelayMs.
   *
   * Safety without ID checking:
   * This implementation is safe without message ID checking because clearAutoHideTimer()
   * is called in showStatusBarMessage() before setting up a new timer. This ensures:
   * 1. Any existing timer is cancelled before a new one is created
   * 2. Only the most recent timer can execute its callback
   * 3. The timer that executes will always correspond to the currently displayed message
   *
   * This approach is simpler than ID-based tracking.
   */
  private setupAutoHideTimer(): void {
    this.autoHideTimer = setTimeout(async () => {
      this.out.infoNoWaiting(`Auto-hiding status bar message`);

      this.hideStatusBarMessage();
    }, this.autoHideDelayMs);
  }
}
