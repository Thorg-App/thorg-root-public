import { AsgardProgressReporter } from './AsgardProgressReporter';
import { AsgardProgressOptions } from './data';

/**
 * Core abstraction for executing operations with progress
 * This is the main interface that library code uses.
 */
export interface AsgardProgressExecutor {
  /**
   * Execute an async operation with progress reporting
   *
   * @param operation - Async operation that receives a progress reporter
   * @param options - Configuration for the progress display
   * @returns Promise resolving to the operation result
   */
  execute<T>(
    operation: (progressReporter: AsgardProgressReporter) => Promise<T>,
    options?: AsgardProgressOptions
  ): Promise<T>;
}

/**
 * No-op implementation for testing or when progress is not needed
 */
export class NoOpProgressExecutor implements AsgardProgressExecutor {
  async execute<T>(
    operation: (progress: AsgardProgressReporter) => Promise<T>,
    _options?: AsgardProgressOptions
  ): Promise<T> {
    const noOpReporter: AsgardProgressReporter = {
      report: () => {},
      isCancelled: () => false,
      onCancelled: () => {},
    };

    return operation(noOpReporter);
  }
}
