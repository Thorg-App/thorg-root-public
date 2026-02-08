import { AwaitSettledApiResponse } from '@thorg/core-shared';
import { KernelSettleOutcome, WaitForKernelSettledResult } from '@thorg/core-shared';

/**
 * Result of processing an await-settled API response.
 * Contains the result to return and whether user notification is needed.
 */
export interface ProcessedSettleResponse {
  readonly result: WaitForKernelSettledResult;
  /** If present, indicates an error message to show the user. */
  readonly notifyUserMessage?: string;
}

/**
 * Pure function to process the API response into a domain result.
 *
 * Extracted for testability - VSCode wrapper delegates to this function.
 *
 * @param response - API response from server
 * @param operationMessage - The original request message for context in error messages
 * @returns Processed result with optional user notification
 */
export function processSettleResponse(
  response: AwaitSettledApiResponse,
  operationMessage: string
): ProcessedSettleResponse {
  if (response.settled) {
    return {
      result: { outcome: 'SETTLED' },
    };
  } else {
    const failureMessage = `${operationMessage} - timed out waiting for completion`;
    return {
      result: {
        outcome: 'TIMED_OUT',
        failureMessage,
      },
      notifyUserMessage: failureMessage,
    };
  }
}

/**
 * Pure function to handle errors during settle waiting.
 *
 * @param error - The error that occurred
 * @param operationMessage - The original request message for context in error messages
 * @returns Processed result with user notification
 */
export function processSettleError(
  error: unknown,
  operationMessage: string
): ProcessedSettleResponse {
  const failureMessage = `${operationMessage} - error waiting for completion`;
  return {
    result: {
      outcome: 'ERROR' as KernelSettleOutcome,
      failureMessage,
    },
    notifyUserMessage: failureMessage,
  };
}
