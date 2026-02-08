import { ThorgBaseError, ThorgErrorOptions } from '@thorg/core-shared';

/**
 * Custom error class for errors originating from the {@link ThorgServerStarter}.
 * This class extends {@link ThorgBaseError} to provide structured error information
 * specific to server starting and management operations.
 *
 * @example
 * ```typescript
 * import { ThorgServerStarterError, ThorgServerStarterErrorMessages } from './';
 * import { Val, ValType } from '../logging';
 *
 * if (!options.jarPath) {
 *   throw new ThorgServerStarterError({
 *     message: ThorgServerStarterErrorMessages.MISSING_JAR_PATH,
 *     values: [new Val(options, ValType.OBJ_USER_SPECIFIC, 'optionsSnapshot')]
 *   });
 * }
 * ```
 */
export class ThorgServerStarterError extends ThorgBaseError {
  /**
   * Constructs a new `ThorgServerStarterError`.
   * @param opts - Options for configuring the error, conforming to {@link ThorgErrorOptions}.
   */
  constructor(opts: ThorgErrorOptions) {
    super(opts);
    this.name = ThorgServerStarterError.name;
    // Ensure correct prototype chain for instanceof checks
    Object.setPrototypeOf(this, ThorgServerStarterError.prototype);
  }
}
