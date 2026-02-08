/**
 * Result of a throttled function call, indicating whether it was executed or discarded.
 */
export type ThrottleResult<T> = { executed: true; value: T } | { executed: false; value: undefined };
