import { Val, ValType } from '@thorg/core-shared';
import { EpochMillis } from '../data/EpochMillis';

/**
 * Represents a date in YYYY_MM_DD format.
 *
 * Provides immutable date representation with:
 * - Individual year, month, day components for easy testing
 * - Formatted string in log file naming convention
 * - Structured logging support
 *
 * @example
 * ```typescript
 * const date = DateString.fromEpochMillis(EpochMillis.now());
 * console.log(date.formattedString); // "2025_11_14"
 * console.log(date.year, date.month, date.day); // 2025, 11, 14
 * ```
 */
export class DateString {
  /**
   * Private constructor - use static factory methods.
   */
  private constructor(
    public readonly year: number,
    public readonly month: number,
    public readonly day: number
  ) {
    // Validation
    if (!Number.isInteger(year) || year < 1970 || year > 9999) {
      throw new Error(`Invalid year: ${year}`);
    }
    if (!Number.isInteger(month) || month < 1 || month > 12) {
      throw new Error(`Invalid month: ${month}`);
    }
    if (!Number.isInteger(day) || day < 1 || day > 31) {
      throw new Error(`Invalid day: ${day}`);
    }
  }

  /**
   * Creates DateString from year, month, day components.
   *
   * @param year - Year (1970-9999)
   * @param month - Month (1-12)
   * @param day - Day (1-31)
   * @returns DateString instance
   * @throws Error if any component is invalid
   */
  static fromComponents(year: number, month: number, day: number): DateString {
    return new DateString(year, month, day);
  }

  /**
   * Creates DateString from EpochMillis timestamp.
   *
   * Uses UTC timezone for date extraction.
   *
   * @param epochMillis - Timestamp to convert
   * @returns DateString representing the UTC date
   */
  static fromEpochMillis(epochMillis: EpochMillis): DateString {
    const date = epochMillis.toDate();
    return new DateString(
      date.getUTCFullYear(),
      date.getUTCMonth() + 1, // getUTCMonth() returns 0-11
      date.getUTCDate()
    );
  }

  /**
   * Creates DateString from JavaScript Date object.
   *
   * Uses UTC timezone for date extraction.
   *
   * @param date - Date to convert
   * @returns DateString representing the UTC date
   */
  static fromDate(date: Date): DateString {
    return new DateString(
      date.getUTCFullYear(),
      date.getUTCMonth() + 1,
      date.getUTCDate()
    );
  }

  /**
   * Parses a date string in YYYY_MM_DD format.
   *
   * @param formatted - String in YYYY_MM_DD format (e.g., "2025_11_14")
   * @returns DateString if parsing succeeds, undefined otherwise
   */
  static parse(formatted: string): DateString | undefined {
    const match = /^(\d{4})_(\d{2})_(\d{2})$/.exec(formatted);
    if (!match) {
      return undefined;
    }

    const year = parseInt(match[1], 10);
    const month = parseInt(match[2], 10);
    const day = parseInt(match[3], 10);

    try {
      return new DateString(year, month, day);
    } catch {
      return undefined;
    }
  }

  /**
   * Gets the formatted string in YYYY_MM_DD format.
   *
   * This format is used in log file names.
   *
   * @returns String like "2025_11_14"
   */
  get formattedString(): string {
    const monthStr = String(this.month).padStart(2, '0');
    const dayStr = String(this.day).padStart(2, '0');
    return `${this.year}_${monthStr}_${dayStr}`;
  }

  /**
   * Converts to JavaScript Date object at start of day (00:00:00 UTC).
   *
   * @returns Date representing midnight UTC of this date
   */
  toDateAtStartOfDay(): Date {
    return new Date(Date.UTC(this.year, this.month - 1, this.day, 0, 0, 0, 0));
  }

  /**
   * Creates a Val for structured logging.
   *
   * @param description - Description for this value in logs
   * @returns Val with DATE_STRING_YYYY_MM_DD type
   */
  toVal(description: string): Val {
    return new Val(this.formattedString, ValType.DATE_STRING_YYYY_MM_DD, description);
  }

  /**
   * Checks if this date equals another.
   *
   * @param other - DateString to compare with
   * @returns true if dates are equal
   */
  equals(other: DateString): boolean {
    return this.year === other.year &&
           this.month === other.month &&
           this.day === other.day;
  }

  /**
   * Checks if this date is before another.
   *
   * @param other - DateString to compare with
   * @returns true if this date is before the other
   */
  isBefore(other: DateString): boolean {
    if (this.year !== other.year) {
      return this.year < other.year;
    }
    if (this.month !== other.month) {
      return this.month < other.month;
    }
    return this.day < other.day;
  }

  /**
   * Checks if this date is after another.
   *
   * @param other - DateString to compare with
   * @returns true if this date is after the other
   */
  isAfter(other: DateString): boolean {
    if (this.year !== other.year) {
      return this.year > other.year;
    }
    if (this.month !== other.month) {
      return this.month > other.month;
    }
    return this.day > other.day;
  }

  /**
   * String representation for debugging.
   */
  toString(): string {
    return `DateString(${this.formattedString})`;
  }
}
