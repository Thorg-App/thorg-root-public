import { DevSubCommand } from '../DevSubCommand';
import { ThorgPanelView } from '../../../../webview';
import { UserNotifierL0 } from '@thorg/core-shared';

export class NotifyOfThorgPanelStateDevSubCommand implements DevSubCommand {
  constructor(private readonly userNotifier: UserNotifierL0) {}

  get uniqueName(): string {
    return 'Notify of Thorg Panel State';
  }

  get description(): string {
    return 'Tells us what the current state of the Thorg Panel is';
  }

  async func(): Promise<void> {
    // Direct check if our Thorg panel view is visible
    const thorgPanel = ThorgPanelView.getInstance();

    const panelInfo = {
      exists: thorgPanel !== undefined,
      visible: thorgPanel?.isVisible() ?? false,
      message: '',
    };

    if (!panelInfo.exists) {
      panelInfo.message = 'Thorg panel not registered yet';
    } else if (panelInfo.visible) {
      panelInfo.message = 'Thorg panel is VISIBLE';
    } else {
      panelInfo.message = 'Thorg panel is HIDDEN';
    }

    const fullMessage =
      `Thorg Panel Status:\n${panelInfo.message}\n` +
      `Panel exists: ${panelInfo.exists ? 'Yes' : 'No'}\n` +
      `Panel visible: ${panelInfo.visible ? 'Yes' : 'No'}`;

    await this.userNotifier.showInfoMessageRaw(fullMessage);
    console.log('Panel detection result:', panelInfo);
  }
}
