import { CreateLogEntryParams, LogEntry } from './LogEntry';

/**
 * Factory for creating {@link LogEntry} instances with auto-incrementing sequence numbers.
 *
 * Each factory instance tracks its own sequence counter. There will typically be one
 * LogEntryFactory per process, so the `origin` field is important to consider when
 * dealing with log sequence numbers across processes.
 */
export class LogEntryFactory {
  private sequenceNumCounter: number = 0;

  constructor(private readonly origin: string) {}

  /**
   * Creates a new LogEntry with an auto-incremented sequence number.
   */
  createLogEntry(params: CreateLogEntryParams): LogEntry {
    return {
      sequenceNum: this.sequenceNumCounter++,
      timestamp: new Date().toISOString(),
      logLevel: params.logLevel,
      clazz: params.className,
      message: params.message,
      values: params.values.map((value) => value.toJson()),
      origin: this.origin,
    };
  }
}
