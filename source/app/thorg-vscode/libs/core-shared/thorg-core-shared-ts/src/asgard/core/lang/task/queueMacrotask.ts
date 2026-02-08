/**
 * Schedules a function to run as a **macrotask** after the specified delay.
 *
 * ### MacroTask & MicroTask
 * MicroTasks scheduled with {@link queueMicrotask} or implicitly via async/await
 * will have higher priority than MacroTasks scheduled with this method.
 *
 * @param fn - The function to execute
 * @param delayMs - The delay in milliseconds before execution (default: 0)
 * @returns A timeout ID that can be used with clearTimeout()
 */
export function queueMacrotask(fn: () => void, delayMs: number = 0): NodeJS.Timeout {
  return setTimeout(fn, delayMs);
}
