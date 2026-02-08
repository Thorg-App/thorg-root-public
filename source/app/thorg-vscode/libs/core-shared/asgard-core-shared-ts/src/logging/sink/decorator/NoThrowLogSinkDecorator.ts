import { LogSink } from '../../LogSink';
import { LogEntry, LogEntryUtil } from '../../data';

/** Use {@link NoThrowLogSinkDecorator.wrap} method to create the
 *  NoThrowLogSinkDecorator wrapper. */
export class NoThrowLogSinkDecorator implements LogSink {
  private constructor(private readonly logSink: LogSink) {}

  async logImpl(logEntry: LogEntry): Promise<void> {
    try {
      return this.logSink.logImpl(logEntry);
    } catch (e: unknown) {
      const safeEntryJson = LogEntryUtil.safeEntryJson(logEntry);

      console.error(`[LOG_SINK_ERROR]: wanted_to_log=[${safeEntryJson}]`);
    }
  }

  static wrap(logSink: LogSink): NoThrowLogSinkDecorator {
    return new NoThrowLogSinkDecorator(logSink);
  }
}
