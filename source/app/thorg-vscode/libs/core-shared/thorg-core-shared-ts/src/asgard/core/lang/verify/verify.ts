/**
 * Verifies that a condition is true. Use for checking conditions that should
 * always be true if the code is correct (internal invariants).
 *
 * @param condition - The condition to verify
 * @param errorMessage - Optional error message
 * @throws {Error} if condition is false
 *
 * @example
 * verify(list.length > 0);
 * verify(index >= 0, 'Index must be non-negative');
 */
export function verify(condition: boolean, errorMessage?: string): asserts condition {
  if (!condition) {
    throw new Error(errorMessage || 'Verification failed');
  }
}
