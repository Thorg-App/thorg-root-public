import { ThorgBaseError, ThorgErrorOptions } from '@thorg/core-shared';

/**
 * Error thrown during combined logs collection operations.
 *
 * This error is used for critical failures during log collection,
 * such as invalid configurations or inability to create output files.
 *
 * For non-critical errors (like individual file read failures),
 * the collection process continues and errors are reported in the result.
 *
 * @example
 * ```typescript
 * throw new CombinedLogsError({
 *   message: 'Invalid date range',
 *   values: [
 *     startMillis.toVal('start-millis'),
 *     endMillis.toVal('end-millis')
 *   ]
 * });
 * ```
 */
export class CombinedLogsError extends ThorgBaseError {
  constructor(opts: ThorgErrorOptions) {
    super(opts);
    this.name = CombinedLogsError.name;
    Object.setPrototypeOf(this, CombinedLogsError.prototype);
  }
}
