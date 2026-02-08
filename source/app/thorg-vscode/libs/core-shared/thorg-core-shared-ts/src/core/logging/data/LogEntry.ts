// [LogEntry (client)](thorg://notes/9d559sn8ke9fbk3l53f7xt0)
// [origin (client)](thorg://notes/sy5628o01z3whbj2fwgj7li)
// [LogSequenceNumbering](thorg://notes/xd17pdufj2kbf01g20y3t0f)
// [timestamp (client)](thorg://notes/k0g7e9jxjaz20a97l8diw7x)

// Re-exported from @asgard/core-shared (implementation moved to asgard layer)
// NOTE: LogEntry.origin is now `string` (was `ClientLogOrigin`). This is a deliberate,
// safe type widening. TypeScript string enums are assignable to `string`, so existing
// consumers passing ClientLogOrigin enum values continue to compile without changes.
export { LogEntryUtil, type LogEntry, type CreateLogEntryParams } from '@asgard/core-shared';

// Re-export ValSerialized for backward compatibility
export type { ValSerialized } from '@asgard/core-shared';

/**
 * Source area where the log entry was created.
 * Thorg-specific: identifies the VSCode process/webview origin.
 */
export enum ClientLogOrigin {
  MAIN_VSC = 'vsc_main',
  WEBVIEW_MAIN = 'vsc_webview_main',
  /** To be used in tests. */
  TESTS = 'vsc_tests',
}
