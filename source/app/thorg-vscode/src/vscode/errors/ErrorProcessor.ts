import {
  IncorrectUserActionError,
  Out,
  OutFactory,
  ThorgBaseError, UserMessage,
  UserNotifierL0,
  ValError, ValType,
} from '@thorg/core-shared';
import { ExtensionMissingError } from '../util/git/exception/ExtensionMissingError';

interface DecoratedError {
  userFacingMessageTitle: string;
  logMessage: string;
  error: unknown;
}

export class ErrorProcessor {
  private out: Out;

  constructor(
    private readonly userNotifier: UserNotifierL0,
    outFactory: OutFactory
  ) {
    this.out = outFactory.getOutForClass('ErrorProcessor');
  }

  processDecoratedError(error: DecoratedError) {
    const errorMessage = error.error instanceof Error ? error.error.message : JSON.stringify(error.error);

    this.userNotifier.showErrorMessageRaw(`[${error.userFacingMessageTitle}]. Reason=[${errorMessage}]`);

    this.out.errorNoWaiting(error.logMessage, new ValError(error.error));
  }

  async processError(e: unknown) {
    // TODO: We are passing the user message but user message does not have values,
    // besides the doc note ids. Hence, if exceptions were thrown see if values
    // are worth being shown to the user. See 'anchor_point.6gNM3WHgdmE0tohdJitz9zwr' for usage.
    if (e instanceof IncorrectUserActionError) {
      this.userNotifier.showWarningMessage(e.userMessage);
    } else if (e instanceof ExtensionMissingError) {
      this.userNotifier.showWarningMessage(e.userMessage);
    } else {
      if (e instanceof ThorgBaseError) {
        if (e.userMessage) {
          // If the error has a user message, show it
          this.userNotifier.showErrorMessage(e.userMessage);
        } else {
          // Let's construct the message especially if there is some document
          // ids in it.
          this.userNotifier.showErrorMessage(new UserMessage(
            e.message,
            e.values
              .filter(v => v.valType === ValType.DOC_NOTE_ID_V2)
              .map(v => v.value)
          ));
        }
      } else {
        const errorMessage = e instanceof Error ? e.message : JSON.stringify(e);

        this.userNotifier.showErrorMessageRaw(errorMessage);
      }
    }

    this.out.errorNoWaiting('An Error occurred', new ValError(e));
  }

  async wrapWithErrorProcessing(promise: Promise<void>) {
    try {
      await promise;
    } catch (e) {
      await this.processError(e);
    }
  }
}
