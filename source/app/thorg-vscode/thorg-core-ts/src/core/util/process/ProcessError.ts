import { ThorgBaseError, ThorgErrorOptions } from '@thorg/core-shared';

/**
 * Custom error class for errors originating from process management operations.
 */
export class ProcessError extends ThorgBaseError {
  constructor(opts: ThorgErrorOptions) {
    super(opts);
    this.name = ProcessError.name;
    Object.setPrototypeOf(this, ProcessError.prototype);
  }
}
