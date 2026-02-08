import { DevSubCommand } from '../DevSubCommand';
import { ThorgTabViewProvider } from '../../../../webview';
import { UserNotifierL0 } from '@thorg/core-shared';

export class ShowReactViewAsTabDevSubCommand implements DevSubCommand {
  constructor(
    private readonly thorgTabViewProvider: ThorgTabViewProvider,
    private readonly userNotifierL0: UserNotifierL0
  ) {}

  get uniqueName(): string {
    return 'Show Thorg React View Thorg As Tab View';
  }

  get description(): string {
    return 'Shows a React View as Tab in VSCode view';
  }

  async func(): Promise<void> {
    // Use the ThorgPanel to create or show the webview
    const result = this.thorgTabViewProvider.createOrShowIfServerIsReady();

    if (!result.wasShown) {
      this.userNotifierL0.showWarningMessageRaw(
        'Thorg server is not ready yet. Cannot show Thorg tab view, try again later'
      );
    }
  }
}
