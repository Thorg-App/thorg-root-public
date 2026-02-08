import { Val } from '../../logging';
import { UserMessage } from './data';

/**
 * Responsible for showing prominent messages to the user.
 *
 * This will be implemented by pop up like interface in VSCode that is
 * readily visible to the user.
 *
 * Notice that the interface does not have Promises and is not meant for
 * 'async'. The reason for this is to avoid blocking the execution flow
 * until the user ACKs the notification messages. See more at
 * [Don't Use Await on Show Message](thorg://notes/8r80nxmzmhc9skfbtnca1ju)
 * */
export interface UserNotifierL0 {
  showErrorMessage(userMessage: UserMessage): void;

  showWarnMessage(userMessage: UserMessage): void;

  // TODO: Do we want ot make these a promise? I am thinking we should refactor these
  // into non-waiting methods. Otherwise the execution is blocked until the user
  // ACKs the messages; which typically we don't want to block.
  showErrorMessageRaw(msg: string): void;

  showErrorMessageWithValues(msg: string, ...values: Val[]): void;

  showWarningMessage(userMessage: UserMessage): void;

  showWarningMessageRaw(msg: string): void;

  showWarningMessageWithValues(msg: string, ...values: Val[]): void;

  showInfoMessage(msg: UserMessage): void;

  showInfoMessageRaw(msg: string): void;
}

export class NoOpUserNotifier implements UserNotifierL0 {
  showWarnMessage(userMessage: UserMessage): void {}

  showInfoMessage(msg: UserMessage): void {}

  showErrorMessageRaw(msg: string): void {
    // No operation
  }

  showErrorMessage(userMessage: UserMessage): void {
    // No operation
  }

  showErrorMessageWithValues(msg: string, ...values: Val[]): void {
    // No operation
  }

  showWarningMessage(userMessage: UserMessage): void {
    // No operation
  }

  showWarningMessageRaw(msg: string): void {
    // No operation
  }

  showWarningMessageWithValues(msg: string, ...values: Val[]): void {
    // No operation
  }

  showInfoMessageRaw(msg: string): void {
    // No operation
  }
}
