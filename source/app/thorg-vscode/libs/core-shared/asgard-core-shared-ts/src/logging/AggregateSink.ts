import { LogSink } from './LogSink';
import { LogEntry } from './data';

/**
 * A {@link LogSink} implementation that aggregates multiple {@link LogSink} instances.
 * When a log method is called on `AggregateSink`, it forwards the call to all
 * configured underlying {@link LogSink} implementations.
 *
 * This is useful for directing log output to multiple destinations simultaneously,
 * for example, to a console and a file, or to different analytical services.
 */
export class AggregateSink implements LogSink {
  private readonly sinks: readonly LogSink[];

  /**
   * Creates an instance of `AggregateSink`.
   * @param sinks An array of {@link LogSink} instances to which log entries will be delegated.
   *              An empty array is permissible, in which case calls to this `AggregateSink`
   *              instance will have no effect. The provided array will be shallow-copied.
   */
  constructor(sinks: readonly LogSink[]) {
    // Create a shallow copy to prevent external modification of the array
    // instance passed to the constructor from affecting the internal state.
    this.sinks = sinks ? [...sinks] : [];
  }

  /**
   * Writes a log entry to all aggregated {@link LogSink} instances.
   * If an error occurs while writing to an individual {@link LogSink} instance,
   * the error will be caught and logged to `console.error`, and processing will
   * continue with the next {@link LogSink} instance.
   *
   * @param logEntry The log entry to write.
   */
  async logImpl(logEntry: LogEntry): Promise<void> {
    for (const sink of this.sinks) {
      try {
        await sink.logImpl(logEntry);
      } catch (error) {
        // Log to system console as a last resort. This prevents one faulty
        // sink from stopping others or crashing the aggregation logic.
        // It also avoids using one of the aggregated 'sink' instances which
        // might be the source of the error or could lead to infinite loops.
        console.error(
          `AggregateSink: Failed to write log to one of its LogSink instances. ` +
            `LogEntry: ${JSON.stringify(logEntry)}. Error details:`,
          error
        );
      }
    }
  }
}
