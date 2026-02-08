import { AsgardProgressReporter, AsgardProgressUpdate, Out, OutFactory, ValError } from '@thorg/core-shared';
import vscode from 'vscode';

/**
 * VSCode-specific progress reporter implementation
 */
export class VSCodeProgressReporter implements AsgardProgressReporter {
  private lastReportedProgress = 0;
  private cancelled = false;
  private readonly cancellationCallbacks: Array<() => void> = [];
  private disposed = false;
  private readonly out: Out;

  constructor(
    private readonly outFactory: OutFactory,
    private readonly progress: vscode.Progress<{
      message?: string;
      increment?: number;
    }>,
    private readonly token?: vscode.CancellationToken
  ) {
    this.out = outFactory.getOutForClass('VSCodeProgressReporter');

    if (token) {
      const disposable = token.onCancellationRequested(() => {
        this.handleCancellation();
      });

      // Clean up listener when reporter is disposed
      this.onCancelled(() => disposable.dispose());
    }
  }

  /**
   * Report progress update
   */
  report(update: AsgardProgressUpdate): void {
    if (this.disposed || this.cancelled) {
      return;
    }

    // Calculate increment based on absolute progress value
    let increment = 0;
    if (update.progressOutOf100 !== undefined) {
      const clampedProgress = Math.max(0, Math.min(100, update.progressOutOf100));
      increment = clampedProgress - this.lastReportedProgress;
      this.lastReportedProgress = clampedProgress;
    }

    try {
      this.progress.report({
        increment: increment,
        message: update.message,
      });
    } catch (error) {
      // Best effort error logging not awaiting on error as this is a progress report.
      //
      // noinspection JSIgnoredPromiseFromCall
      this.out.errorNoWaiting('Failed to report progress:', new ValError(error));
    }
  }

  /**
   * Check if operation is cancelled
   */
  isCancelled(): boolean {
    return this.cancelled || (this.token?.isCancellationRequested ?? false);
  }

  /**
   * Register cancellation callback
   */
  onCancelled(callback: () => void): void {
    if (typeof callback !== 'function') {
      throw new TypeError('Callback must be a function');
    }

    this.cancellationCallbacks.push(callback);

    // Call immediately if already cancelled
    if (this.isCancelled()) {
      callback();
    }
  }

  /**
   * Handle cancellation
   */
  private handleCancellation(): void {
    if (this.cancelled) {
      return;
    }

    this.cancelled = true;
    this.cancellationCallbacks.forEach((callback) => {
      try {
        callback();
      } catch (error) {
        // Best effort error logging here, due to mainly not wanting to make this
        // handler async for now.
        //
        // noinspection JSIgnoredPromiseFromCall
        this.out.errorNoWaiting('Cancellation callback error:', new ValError(error));
      }
    });
  }

  /**
   * Dispose of the reporter
   */
  dispose(): void {
    this.disposed = true;
    this.cancellationCallbacks.length = 0;
  }
}
