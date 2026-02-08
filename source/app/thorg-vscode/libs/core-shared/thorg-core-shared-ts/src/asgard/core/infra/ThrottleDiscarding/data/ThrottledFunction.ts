import { ThrottleResult } from './ThrottleResult';

/**
 * A throttled function wrapper.
 */
export interface ThrottledFunction<T extends (...args: any[]) => any> {
  /**
   * The throttled version of the original function.
   * Returns a ThrottleResult indicating whether the function was executed or discarded.
   */
  (...args: Parameters<T>): ThrottleResult<ReturnType<T>>;
}
