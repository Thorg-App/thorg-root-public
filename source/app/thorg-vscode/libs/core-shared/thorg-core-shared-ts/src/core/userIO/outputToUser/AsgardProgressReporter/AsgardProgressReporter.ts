import { AsgardProgressUpdate } from './data';

/**
 * Progress reporter for long-running operations.
 */
export interface AsgardProgressReporter {
  /** Report progress update */
  report(update: AsgardProgressUpdate): void;

  /** Check if operation was cancelled */
  isCancelled(): boolean;

  /** Register callback for cancellation event */
  onCancelled(callback: () => void): void;
}

export class NoOpAsgardProgressReporter implements AsgardProgressReporter {
  report(_update: AsgardProgressUpdate): void {}

  isCancelled(): boolean {
    return false;
  }

  onCancelled(_callback: () => void): void {}
}
