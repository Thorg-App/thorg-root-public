/**
 * Log severity levels for structured logging.
 *
 * Part of {@link LogEntry}
 *
 * @AnchorPoint("anchor_point.W16frotggpJbPmYoDmNrmDVG.E")
 */
export enum LogLevel {
  ERROR = 'ERROR',
  WARN = 'WARN',

  /**
   * DATA_ERROR:
   * Data validation or logical errors (e.g., malformed user input, business rule violations).
   * Not a system error - the system is functioning correctly, but the data doesn't meet.
   *
   * This should be logged somewhere between INFO and WARN.
   * It is NOT an ERROR level logging. */
  DATA_ERROR = 'DATA_ERROR',
  INFO_HIGHLIGHT = 'INFO_HIGHLIGHT',
  INFO = 'INFO',
  DEBUG = 'DEBUG',
  TRACE = 'TRACE',
}
