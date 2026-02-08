import { EpochMillis } from './EpochMillis';
import { ThorgActivationStartMillis } from "@thorg/core-shared";

// Re-export EpochMillis for convenience
export { EpochMillis };

/**
 * UTC date range with millisecond precision.
 * Both start and end timestamps are INCLUSIVE.
 *
 * @example
 * ```typescript
 * const range: DateRangeUTC = {
 *   startMillis: EpochMillis.parseIso8601('2025-11-14T00:00:00Z')!,
 *   endMillis: EpochMillis.parseIso8601('2025-11-14T23:59:59Z')!
 * };
 * ```
 *
 * See {@link DateRangeUTCUtil} for utility methods.
 */
export interface DateRangeUTC {
  readonly startMillis: EpochMillis;
  readonly endMillis: EpochMillis;
}

export class DateRangeUTCUtil {
  static fromStartTillNow(
    thorgActivationStartMillis: ThorgActivationStartMillis
  ): DateRangeUTC {
    return {
      startMillis: EpochMillis.fromActivationStartMillis(thorgActivationStartMillis),
      endMillis: EpochMillis.now()
    }
  }
}

/**
 * Validates that a date range is valid (end >= start).
 *
 * @param range - The date range to validate
 * @returns true if the range is valid, false otherwise
 */
export function isValidDateRange(range: DateRangeUTC): boolean {
  return !range.endMillis.isBefore(range.startMillis);
}
