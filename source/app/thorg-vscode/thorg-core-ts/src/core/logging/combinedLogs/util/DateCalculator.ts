import { DateRangeUTC } from '../data/DateRangeUTC';
import { DateString } from './DateString';

/**
 * Utility for calculating date ranges.
 *
 * Provides robust date arithmetic that correctly handles:
 * - Month boundaries
 * - Year boundaries
 * - Leap years
 */
export class DateCalculator {
  /**
   * Calculates all dates (as DateString) within a UTC date range.
   *
   * Strategy:
   * - Uses JavaScript Date object for reliable date arithmetic
   * - Increments by adding milliseconds (avoids setDate issues)
   * - Converts each date to DateString for formatting
   *
   * @param range - UTC date range (inclusive on both ends)
   * @returns Immutable array of DateString objects for each day in range
   *
   * @example
   * ```typescript
   * const range = {
   *   startMillis: EpochMillis.parseIso8601('2025-01-31T10:00:00Z')!,
   *   endMillis: EpochMillis.parseIso8601('2025-02-02T14:00:00Z')!
   * };
   * const dates = DateCalculator.calculateDateStringsInRange(range);
   * // Returns: [DateString(2025_01_31), DateString(2025_02_01), DateString(2025_02_02)]
   * ```
   */
  static calculateDateStringsInRange(range: DateRangeUTC): ReadonlyArray<DateString> {
    const dateStrings: DateString[] = [];

    // Convert to dates at start of day (midnight UTC)
    const startDate = range.startMillis.toDate();
    startDate.setUTCHours(0, 0, 0, 0);

    const endDate = range.endMillis.toDate();
    endDate.setUTCHours(0, 0, 0, 0);

    // Iterate through each day using date arithmetic
    const currentDate = new Date(startDate);
    const ONE_DAY_MILLIS = 24 * 60 * 60 * 1000;

    while (currentDate <= endDate) {
      // Extract date components and create DateString
      const dateString = DateString.fromDate(currentDate);
      dateStrings.push(dateString);

      // Move to next day by adding milliseconds (reliable across month/year boundaries)
      currentDate.setTime(currentDate.getTime() + ONE_DAY_MILLIS);
    }

    return Object.freeze(dateStrings);
  }
}
