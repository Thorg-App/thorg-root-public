import { ThrottleDiscardingOptions } from './data/ThrottleDiscardingOptions';
import { ThrottleResult } from './data/ThrottleResult';
import { ThrottledFunction } from './data/ThrottledFunction';

/**
 * Note: For async see {@link throttleDiscardingAsync}
 *
 * Creates a throttled version of a synchronous function that discards intermediate calls.
 * Only allows the function to be called once per throttle interval.
 *
 * Note: The use of `any[]` in the function constraint is intentional. It allows the generic T
 * to capture the exact function signature while still accepting any function type.
 * TypeScript will preserve full type safety for the specific function passed in.
 *
 * @param fn The synchronous function to throttle
 * @param options Throttle configuration options
 * @returns A throttled version of the function
 *
 * @example
 * ```typescript
 * const throttled = throttleDiscarding(
 *   (value: number) => {
 *     console.log("Processing:", value);
 *     return value * 2;
 *   },
 *   { intervalMs: 1000 }
 * );
 *
 * const result1 = throttled(5);
 * if (result1.executed) {
 *   console.log("Result:", result1.value); // 10
 * }
 *
 * const result2 = throttled(10); // Called immediately after
 * if (!result2.executed) {
 *   console.log("Call was throttled");
 * }
 * ```
 */
export function throttleDiscarding<T extends (...args: any[]) => any>(
  fn: T,
  options: ThrottleDiscardingOptions
): ThrottledFunction<T> {
  let lastExecutionTime = 0;
  const { intervalMs } = options;

  return function (this: unknown, ...args: Parameters<T>): ThrottleResult<ReturnType<T>> {
    const now = Date.now();

    if (now - lastExecutionTime >= intervalMs) {
      lastExecutionTime = now;
      const value = fn.apply(this, args) as ReturnType<T>;
      return { executed: true, value };
    } else {
      return { executed: false, value: undefined };
    }
  };
}
