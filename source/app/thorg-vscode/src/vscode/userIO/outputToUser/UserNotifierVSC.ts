import * as vscode from 'vscode';
import {
  Out,
  OutFactory,
  runWithDelayOrRightAway,
  UserMessage,
  UserNotifierL0,
  Val,
  ValType,
} from '@thorg/core-shared';
import { ThorgCoreConstants } from '@thorg/core';

/** Responsible for showing the user informational messages. */
export class UserNotifierVSC implements UserNotifierL0 {
  private out: Out;
  private readonly constructedTimestampMillis: number;

  constructor(outFactory: OutFactory) {
    this.out = outFactory.getOutForClass('UserNotifierVSC');
    this.constructedTimestampMillis = Date.now();
  }

  showWarnMessage(userMessage: UserMessage): void {
    this.showWarningMessageRaw(userMessage.getFormattedMessage());
  }

  showInfoMessage(msg: UserMessage): void {
    this.showInfoMessageRaw(msg.getFormattedMessage());
  }

  showErrorMessage(userMessage: UserMessage): void {
    this.showErrorMessageRaw(userMessage.getFormattedMessage());
  }

  showErrorMessageWithValues(msg: string, ...values: Val[]): void {
    this.showErrorMessageRaw(this.formatMessageWithValues(msg, values));
  }

  showWarningMessage(userMessage: UserMessage): void {
    this.showWarningMessageRaw(userMessage.getFormattedMessage());
  }

  private formatMessageWithValues(msg: string, values: Val[]) {
    return `${msg} [${values.map((v) => v.toUserString()).join(', ')}]`;
  }

  showWarningMessageWithValues(msg: string, ...values: Val[]): void {
    this.showWarningMessageRaw(this.formatMessageWithValues(msg, values));
  }

  /**
   * NOTE this approach has a KNOWN limitation that we DEEM acceptable:
   *
   * If multiple messages are shown at different times after construction,
   * each gets a different delay. This could lead to messages appearing out of order:
   * - Message at 100ms after construction: gets 400ms delay (appears at 500ms)
   * - Message at 300ms after construction: gets 200ms delay (appears at 500ms)
   * - Message at 400ms after construction: gets 100ms delay (appears at 500ms)
   * */
  getDelay(): number {
    const millisSinceConstruction = Date.now() - this.constructedTimestampMillis;

    const totalDelay = ThorgCoreConstants.VSCode.ShowMessage.DelayOnStartMillis;

    return Math.max(0, totalDelay - millisSinceConstruction);
  }

  showErrorMessageRaw(msg: string): void {
    const errorMessageFunc = () => {
      /** [Dont Use Await on Show Message](thorg://notes/8r80nxmzmhc9skfbtnca1ju) */
      vscode.window
        .showErrorMessage(msg)
        .then((r) =>
          this.out.errorNoWaiting('Error message shown to user', new Val(msg, ValType.USER_INFO_MESSAGE))
        );
    };

    runWithDelayOrRightAway(errorMessageFunc, this.getDelay());
  }

  showInfoMessageRaw(msg: string): void {
    const infoMessageFunc = () => {
      /** [Dont Use Await on Show Message](thorg://notes/8r80nxmzmhc9skfbtnca1ju) */
      vscode.window
        .showInformationMessage(msg)
        .then((r) =>
          this.out.infoNoWaiting('Informational message shown to user', new Val(msg, ValType.USER_INFO_MESSAGE))
        );
    };

    runWithDelayOrRightAway(infoMessageFunc, this.getDelay());
  }

  showWarningMessageRaw(msg: string): void {
    const warnMessageFunc = () => {
      /** [Dont Use Await on Show Message](thorg://notes/8r80nxmzmhc9skfbtnca1ju) */
      vscode.window
        .showWarningMessage(msg)
        .then((r) =>
          this.out.warnNoWaiting('Warning message shown to user', new Val(msg, ValType.USER_INFO_MESSAGE))
        );
    };

    runWithDelayOrRightAway(warnMessageFunc, this.getDelay());
  }
}
