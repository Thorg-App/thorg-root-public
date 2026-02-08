import { EpochMillis } from '../../data/EpochMillis';
import { ReadInVal } from './ReadInVal';

/**
 * Represents a single log line read from combined logs.
 *
 * Supports three log formats:
 * - Client logs (vsc_client*.log)
 * - Server logs (server_logs*.log)
 * - Pre-init logs (vsc_client_pre_init*.log)
 *
 * All formats share common required fields (timestamp, clazz, level, message, origin, sequenceNum).
 * Optional fields (values, log_level) may be present or absent in any format.
 */
export interface ReadInLogLine {
  // Required fields (present in all log formats)

  /** Parsed timestamp with millisecond precision */
  readonly timestamp: EpochMillis;

  /** Class name that generated the log */
  readonly clazz: string;

  /** Log level (info, warn, error, debug) */
  readonly level: string;

  /** Log message */
  readonly message: string;

  /** Origin identifier (e.g., 'vsc_main', 'server') */
  readonly origin: string;

  /** Sequence number for ordering within origin */
  readonly sequenceNum: number;

  /** Array of structured values (may be missing in some log lines) */
  readonly values?: ReadonlyArray<ReadInVal>;

  // Optional fields

  /** Log level field (may be present in client, server, or pre-init logs) */
  readonly log_level?: string;
}

/**
 * Validates that an object has required log line fields.
 * Does NOT validate timestamp parsing or values array contents.
 * Note: 'values' field is optional and may be missing.
 */
export function hasRequiredLogLineFields(obj: unknown): boolean {
  if (typeof obj !== 'object' || obj === null) {
    return false;
  }

  const candidate = obj as Record<string, unknown>;

  return (
    typeof candidate.clazz === 'string' &&
    typeof candidate.level === 'string' &&
    typeof candidate.message === 'string' &&
    typeof candidate.origin === 'string' &&
    typeof candidate.sequenceNum === 'number' &&
    typeof candidate.timestamp === 'string' &&
    (candidate.values === undefined || Array.isArray(candidate.values))
  );
}

