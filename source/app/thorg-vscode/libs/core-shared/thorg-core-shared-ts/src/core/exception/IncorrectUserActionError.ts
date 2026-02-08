import { ThorgBaseError, ThorgErrorOptions } from './ThorgBaseError';
import { UserMessage } from '../userIO/outputToUser/data';

/**
 * Options for constructing an {@link IncorrectUserActionError} error.
 *
 * Extends {@link ThorgErrorOptions} to include a user message.
 */
export interface IncorrectUserActionOptions extends ThorgErrorOptions {
  /**
   * A user-friendly message that can be displayed to the end user.
   * This should explain what the user did incorrectly and potentially
   * how to correct the action.
   */
  userMessage: UserMessage;
}

/**
 * Exception class for when a user performs an action incorrectly.
 * This error type is intended to be used when the user has made an error
 * in their interaction with the system, rather than a system failure.
 *
 * The error includes a user-friendly message that can be displayed directly
 * to the user to help them understand and correct their mistake.
 */
export class IncorrectUserActionError extends ThorgBaseError {
  /**
   * The user-friendly message associated with this error.
   *
   * This message is intended to be displayed to the end user.
   */
  public readonly userMessage: UserMessage;

  /**
   * Constructs a new `IncorrectUserAction` error.
   * @param opts - Options for configuring the error, conforming to {@link IncorrectUserActionOptions}.
   */
  constructor(opts: IncorrectUserActionOptions) {
    super({
      message: opts.message,
      cause: opts.cause,
      values: opts.values,
    });

    this.name = IncorrectUserActionError.name;
    this.userMessage = opts.userMessage;

    // Ensure correct prototype chain for instanceof checks
    Object.setPrototypeOf(this, IncorrectUserActionError.prototype);
  }
}
