import { ThorgCoreSharedConstants } from '../../ThorgCoreSharedConstants';

export namespace StatusBar {
  export const Constants = {
    DEFAULT_AUTO_HIDE_MILLIS: ThorgCoreSharedConstants.StatusBar.DEFAULT_AUTO_HIDE_MILLIS,
  };
}

/**
 * Interface for less intrusive message.
 *
 * For example status bar at the bottom would be implementation of this interface.
 * */
export interface StatusBar {
  showStatusBarMessage(message: string): void;

  hideStatusBarMessage(): void;
}

export class NoOpStatusBar implements StatusBar {
  hideStatusBarMessage(): void {}

  async showStatusBarMessage(message: string): Promise<void> {
    // No operation, does nothing
  }
}
