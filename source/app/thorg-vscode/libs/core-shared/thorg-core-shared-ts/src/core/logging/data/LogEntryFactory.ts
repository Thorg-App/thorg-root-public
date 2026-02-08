// [origin (client)](thorg://notes/sy5628o01z3whbj2fwgj7li)
// Re-exported from @asgard/core-shared (implementation moved to asgard layer)
// NOTE: LogEntryFactory constructor now takes `string` (was `ClientLogOrigin`).
// TypeScript string enums are assignable to `string`, so existing callers passing
// ClientLogOrigin enum values continue to compile without changes.
export { LogEntryFactory } from '@asgard/core-shared';
