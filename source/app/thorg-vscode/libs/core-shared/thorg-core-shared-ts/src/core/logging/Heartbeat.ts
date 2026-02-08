import { Disposable } from '../util/lifecycle/Disposable';
import { Out } from './Out';
import { Val } from './data/Val';
import { ValType } from './data/ValType';

/** Default heartbeat interval: 1 minute. */
const DEFAULT_INTERVAL_MS = 60000;

/**
 * A reusable heartbeat utility that logs timestamped messages at a regular interval.
 *
 * The heartbeat starts immediately upon calling `start()` and continues until `dispose()` is called.
 * Useful for monitoring that a component is still alive and responsive.
 *
 * @example
 * ```typescript
 * const heartbeat = new Heartbeat(out);
 * heartbeat.start();
 * // ... later when done
 * heartbeat.dispose();
 * ```
 */
export class Heartbeat implements Disposable {
  private readonly out: Out;
  private readonly intervalMs: number;
  private intervalId: ReturnType<typeof setInterval> | null = null;

  /**
   * Creates a new Heartbeat instance.
   *
   * @param out - The logging interface to use for heartbeat messages.
   * @param intervalMs - The interval between heartbeat logs in milliseconds. Defaults to 60000 (1 minute).
   */
  constructor(out: Out, intervalMs: number = DEFAULT_INTERVAL_MS) {
    this.out = out;
    this.intervalMs = intervalMs;
  }

  /**
   * Starts the heartbeat interval. If already started, this is a no-op.
   */
  start(): void {
    if (this.intervalId !== null) {
      return; // Already started, no-op
    }

    this.intervalId = setInterval(() => {
      this.logHeartbeat();
    }, this.intervalMs);
  }

  /**
   * Stops the heartbeat interval and releases resources.
   * Safe to call multiple times or before start().
   */
  dispose(): void {
    if (this.intervalId !== null) {
      clearInterval(this.intervalId);
      this.intervalId = null;
    }
  }

  private logHeartbeat(): void {
    this.out.infoNoWaiting('Heartbeat', new Val(Date.now(), ValType.EPOCH_MILLIS));
  }
}
