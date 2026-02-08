/**
 * Creates a lazily-initialized value that is computed only once on first access.
 *
 * This function implements the lazy initialization pattern, deferring expensive
 * computations until the value is actually needed. The computed value is cached
 * and returned on all subsequent accesses.
 *

 * @example
 * ```typescript
 * // Simple usage
 * const expensiveValue = lazy(() => {
 *   console.log("Computing...");
 *   return computeExpensiveOperation();
 * });
 *
 * const result1 = expensiveValue(); // Logs "Computing..." and returns value
 * const result2 = expensiveValue(); // Returns cached value without computing
 * ```
 *
 *
 * @example
 * ```typescript
 * // Usage with async initialization (returns Promise)
 * class ApiClient {
 *   private static readonly schema = lazy(async () => {
 *     const response = await fetch('/api/schema');
 *     return response.json();
 *   });
 *
 *   static async getSchema() {
 *     // Note: This returns the same Promise instance on every call
 *     return this.schema();
 *   }
 * }
 * ```
 *
 * @template T The type of the value being lazily initialized
 * @param initializer A function that computes the value. This will only be called once.
 * @returns A function that returns the lazily-initialized value
 *
 * @since 1.0.0
 */
export function lazy<T>(initializer: () => T): () => T {
  let value: T;
  let wasComputed = false;

  return () => {
    if (!wasComputed) {
      value = initializer();

      wasComputed = true;
    }

    return value;
  };
}
