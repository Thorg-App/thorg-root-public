import { AsgardQuickInputOptions, AsgardQuickInputResult } from './data';

/**
 * Core abstraction for executing quick input operations
 * This is the main interface that library code uses.
 */
export interface AsgardQuickInputExecutor {
  /**
   * Execute a quick input operation with validation
   *
   * @param options - Configuration for the input display (includes optional validator)
   * @returns Promise resolving to the input result
   */
  execute(options: AsgardQuickInputOptions): Promise<AsgardQuickInputResult>;
}

/**
 * No-op implementation for testing or when input is not needed
 */
export class NoOpQuickInputExecutor implements AsgardQuickInputExecutor {
  constructor(private readonly mockValue?: string) {}

  async execute(_options: AsgardQuickInputOptions): Promise<AsgardQuickInputResult> {
    if (this.mockValue === undefined) {
      return { cancelled: true };
    }

    return {
      value: this.mockValue,
      cancelled: false,
    };
  }
}
