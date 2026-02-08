import { Out, OutFactory, StatusBar, UserNotifierL0, Val, ValError, ValType } from '@thorg/core-shared';
import { UserMessageFactory } from './UserMessageFactory';
import { UserMessage } from '@thorg/core-shared';
import { AbsoluteFilePath, ThorgConfigFile } from '../file';
import { WorkspaceFoundResult } from '../startup';
import { ValidationIssue } from '../startup/initialSetup/InitialSetupFlowRunner/ThorgInitialSetupData/StartupSetupConfigNoDefaults/storeL2/impl/InitSetupPersistableFilteringValidator';

/**
 * Higher level abstraction of user notification that abstracts message
 * creation and notification.
 *
 * Additionally, it allows us to offload out messages away from the implementation. */
export class UserNotifierL1 {
  private readonly out: Out;

  constructor(
    private readonly userMessageFactory: UserMessageFactory,
    private readonly userNotifier: UserNotifierL0,
    private readonly statusBar: StatusBar,
    outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('UserNotifierL1');
  }

  failedToConnectToServer(error: any) {
    const userMessage = this.userMessageFactory.failedToConnectToServer(error);

    this._showErrorMessage(userMessage);
  }

  thorgActivated(workspaceFoundResult: WorkspaceFoundResult) {
    this._showInfoMessage(this.userMessageFactory.thorgActivated(workspaceFoundResult));
  }

  initSetup_ShowUserHasCancelled() {
    this.statusBar.showStatusBarMessage('User has cancelled Initial Thorg setup');

    this._showWarnMessage(this.userMessageFactory.initSetup_UserHasCancelled());
  }

  initSetup_ShowPreExistingDataHadValidationIssues(issues: ValidationIssue[]) {
    this.statusBar.showStatusBarMessage('Pre-existing Thorg setup data had validation issues');

    this._showWarnMessage(this.userMessageFactory.initSetup_PreExistingDataHadValidationIssues(issues));
  }

  initSetup_failedToAutoInstallJavaMakeSureInternetIsConnectedAndRestartOrEnterJava(error: any) {
    this.statusBar.showStatusBarMessage('Failed to auto-install java.');

    this.out.errorNoWaiting(
      'Failed to auto install java (could be due to internet connection).',
      new ValError(error)
    );

    this._showWarnMessage(
      this.userMessageFactory.initSetup_failedToAutoInstallJavaMakeSureInternetIsConnectedAndRestartOrEnterJava(
        error
      )
    );
  }

  serverDependentCommandCalledWhileServerIsNotReady(param: { commandId: string }) {
    this._showWarnMessage(this.userMessageFactory.serverDependentCommandCalledWhileServerIsNotReady(param));
  }

  /**
   * Notify user that EULA was rejected and extension cannot activate.
   */
  eulaRejected(): void {
    this.userNotifier.showWarningMessageRaw(
      'Thorg requires acceptance of the End-User License Agreement to activate. ' +
        'The extension will remain inactive until the EULA is accepted. ' +
        "Please restart visual studio code to accept Thorg's EULA."
    );
  }

  private _showInfoMessage(userMessage: UserMessage) {
    return this.userNotifier.showInfoMessage(userMessage);
  }

  private _showWarnMessage(userMessage: UserMessage) {
    return this.userNotifier.showWarnMessage(userMessage);
  }

  private _showErrorMessage(userMessage: UserMessage) {
    return this.userNotifier.showErrorMessage(userMessage);
  }
}
