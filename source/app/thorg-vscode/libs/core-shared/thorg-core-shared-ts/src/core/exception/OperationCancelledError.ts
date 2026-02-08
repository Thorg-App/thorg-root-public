import { ThorgBaseError } from './ThorgBaseError';

/**
 * Error thrown when operation is cancelled
 */
export class OperationCancelledError extends ThorgBaseError {
  constructor() {
    super({
      message: 'Operation cancelled by user',
    });
  }
}
