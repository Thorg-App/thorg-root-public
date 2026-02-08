import { ThorgActivationStartMillis, Val, ValType } from '@thorg/core-shared';

/**
 * Represents milliseconds since epoch (January 1, 1970 00:00:00 UTC).
 *
 * Provides type-safe wrapper for timestamp values with:
 * - Structured logging support via toVal()
 * - Immutability
 * - Explicit conversions
 *
 * @example
 * ```typescript
 * const timestamp = EpochMillis.fromDate(new Date());
 * const parsed = EpochMillis.fromMillis(Date.parse('2025-11-14T10:00:00Z'));
 *
 * // Structured logging
 * out.info('Processing', timestamp.toVal('start-time'));
 * ```
 */
export class EpochMillis {
  /**
   * Private constructor - use static factory methods.
   */
  private constructor(private readonly value: number) {
    if (!Number.isFinite(value) || value < 0) {
      throw new Error(`Invalid epoch millis value: ${value}`);
    }
  }

  static fromActivationStartMillis(thorgActivationStartMillis: ThorgActivationStartMillis) {
    return new EpochMillis(thorgActivationStartMillis);
  }

  /**
   * Creates EpochMillis from a numeric value.
   *
   * @param millis - Milliseconds since epoch (must be non-negative and finite)
   * @returns EpochMillis instance
   * @throws Error if value is invalid (negative, NaN, or infinite)
   */
  static fromMillis(millis: number): EpochMillis {
    return new EpochMillis(millis);
  }

  /**
   * Creates EpochMillis from a Date object.
   *
   * @param date - Date to convert
   * @returns EpochMillis instance
   */
  static fromDate(date: Date): EpochMillis {
    return new EpochMillis(date.getTime());
  }

  /**
   * Creates EpochMillis representing the current moment.
   *
   * @returns EpochMillis for current time
   */
  static now(): EpochMillis {
    return new EpochMillis(Date.now());
  }

  /**
   * Parses an ISO8601 timestamp string to EpochMillis.
   *
   * @param isoString - ISO8601 formatted string (e.g., "2025-11-14T10:30:45.123Z")
   * @returns EpochMillis if parsing succeeds, undefined otherwise
   */
  static parseIso8601(isoString: string): EpochMillis | undefined {
    try {
      const millis = Date.parse(isoString);
      if (isNaN(millis)) {
        return undefined;
      }
      return new EpochMillis(millis);
    } catch {
      return undefined;
    }
  }

  /**
   * Gets the raw milliseconds value.
   *
   * @returns Number of milliseconds since epoch
   */
  get millis(): number {
    return this.value;
  }

  /**
   * Converts to Date object.
   *
   * @returns Date representing this timestamp
   */
  toDate(): Date {
    return new Date(this.value);
  }

  /**
   * Creates a Val for structured logging.
   *
   * @param description - Description for this value in logs
   * @returns Val with EPOCH_MILLIS type
   */
  toVal(description: string): Val {
    return new Val(this.value, ValType.EPOCH_MILLIS, description);
  }

  /**
   * Compares this timestamp with another.
   *
   * @param other - EpochMillis to compare with
   * @returns true if this timestamp is before the other
   */
  isBefore(other: EpochMillis): boolean {
    return this.value < other.value;
  }

  /**
   * Compares this timestamp with another.
   *
   * @param other - EpochMillis to compare with
   * @returns true if this timestamp is after the other
   */
  isAfter(other: EpochMillis): boolean {
    return this.value > other.value;
  }

  /**
   * Compares this timestamp with another.
   *
   * @param other - EpochMillis to compare with
   * @returns true if timestamps are equal
   */
  equals(other: EpochMillis): boolean {
    return this.value === other.value;
  }

  /**
   * Checks if this timestamp is within a range (inclusive).
   *
   * @param start - Start of range
   * @param end - End of range
   * @returns true if this timestamp is within [start, end]
   */
  isWithinRange(start: EpochMillis, end: EpochMillis): boolean {
    return this.value >= start.value && this.value <= end.value;
  }

  /**
   * String representation for debugging.
   */
  toString(): string {
    return `EpochMillis(${this.value})`;
  }
}
