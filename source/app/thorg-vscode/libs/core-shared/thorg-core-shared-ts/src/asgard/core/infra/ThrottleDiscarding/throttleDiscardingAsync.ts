import { ThrottleDiscardingOptions } from './data/ThrottleDiscardingOptions';
import { ThrottleResult } from './data/ThrottleResult';

/**
 * Note for sync version: see {@link throttleDiscarding}
 *
 * Creates a throttled version of an async function that discards intermediate calls.
 * Only allows the function to be called once per throttle interval.
 *
 * @param fn The async function to throttle
 * @param options Throttle configuration options
 * @returns A throttled version of the async function
 *
 * @example
 * ```typescript
 * const throttledApiCall = throttleDiscardingAsync(
 *   async (id: string) => {
 *     const response = await fetch(`/api/data/${id}`);
 *     return response.json();
 *   },
 *   { intervalMs: 2000 }
 * );
 *
 * const result = await throttledApiCall("123");
 * if (result.executed) {
 *   console.log("Data received:", result.value);
 * } else {
 *   console.log("API call was throttled");
 * }
 * ```
 */
export function throttleDiscardingAsync<T extends (...args: any[]) => Promise<any>>(
  fn: T,
  options: ThrottleDiscardingOptions
): T extends (...args: any[]) => Promise<infer R>
  ? (...args: Parameters<T>) => Promise<ThrottleResult<R>>
  : never {
  let lastExecutionTime = 0;
  const { intervalMs } = options;

  return async function (this: unknown, ...args: Parameters<T>) {
    const now = Date.now();

    if (now - lastExecutionTime >= intervalMs) {
      lastExecutionTime = now;

      const value = await fn.apply(this, args);
      return { executed: true, value };
    } else {
      return { executed: false, value: undefined };
    }
  } as any;
}
