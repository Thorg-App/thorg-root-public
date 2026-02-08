/**
 * Utility class for classifying and identifying various types of errors.
 * Provides static methods to inspect error objects and determine their classification.
 */
export class ErrorClassificationUtil {
  /**
   * Checks if an error indicates a connection refused (ECONNREFUSED).
   * This typically happens when nothing is listening on the port.
   * Axios wraps the underlying Node.js error, so we need to check both
   * the error message and the error code.
   *
   * @param error - The error to check
   * @returns true if the error is a connection refused error, false otherwise
   *
   * @example
   * ```typescript
   * try {
   *   await axios.get('http://localhost:8080');
   * } catch (error) {
   *   if (ErrorClassificationUtil.isConnectionRefusedError(error)) {
   *     // Handle connection refused scenario
   *   }
   * }
   * ```
   */
  static isConnectionRefusedError(error: unknown): boolean {
    if (error instanceof Error) {
      // Check error message for common patterns
      const message = error.message.toLowerCase();
      if (message.includes('econnrefused') || message.includes('connection refused')) {
        return true;
      }

      // Check for axios error with code property
      const axiosError = error as { code?: string; cause?: { code?: string } };
      if (axiosError.code === 'ECONNREFUSED') {
        return true;
      }

      // Axios may wrap the error in a cause property
      if (axiosError.cause?.code === 'ECONNREFUSED') {
        return true;
      }
    }
    return false;
  }
}
