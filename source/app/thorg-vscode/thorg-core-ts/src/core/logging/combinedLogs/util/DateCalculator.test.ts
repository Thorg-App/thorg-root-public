import { describe, it, expect } from 'vitest';
import { DateCalculator } from './DateCalculator';
import { DateRangeUTC } from '../data/DateRangeUTC';
import { EpochMillis } from '../data/EpochMillis';
import { DateString } from './DateString';

describe('DateCalculator', () => {
  describe('calculateDateStringsInRange', () => {
    describe('GIVEN a single day range', () => {
      it('THEN should return one date', () => {
        // GIVEN
        const range: DateRangeUTC = {
          startMillis: EpochMillis.parseIso8601('2025-11-14T10:00:00Z')!,
          endMillis: EpochMillis.parseIso8601('2025-11-14T14:00:00Z')!,
        };

        // WHEN
        const result = DateCalculator.calculateDateStringsInRange(range);

        // THEN
        expect(result).toHaveLength(1);
        expect(result[0].formattedString).toBe('2025_11_14');
      });
    });

    describe('GIVEN a range spanning exactly two days', () => {
      it('THEN should return both dates', () => {
        // GIVEN
        const range: DateRangeUTC = {
          startMillis: EpochMillis.parseIso8601('2025-11-14T22:00:00Z')!,
          endMillis: EpochMillis.parseIso8601('2025-11-15T02:00:00Z')!,
        };

        // WHEN
        const result = DateCalculator.calculateDateStringsInRange(range);

        // THEN
        expect(result).toHaveLength(2);
        expect(result[0].formattedString).toBe('2025_11_14');
        expect(result[1].formattedString).toBe('2025_11_15');
      });
    });

    describe('GIVEN a range spanning three days', () => {
      it('THEN should return all three dates in order', () => {
        // GIVEN
        const range: DateRangeUTC = {
          startMillis: EpochMillis.parseIso8601('2025-11-14T00:00:00Z')!,
          endMillis: EpochMillis.parseIso8601('2025-11-16T23:59:59Z')!,
        };

        // WHEN
        const result = DateCalculator.calculateDateStringsInRange(range);

        // THEN
        expect(result).toHaveLength(3);
        expect(result[0].formattedString).toBe('2025_11_14');
        expect(result[1].formattedString).toBe('2025_11_15');
        expect(result[2].formattedString).toBe('2025_11_16');
      });
    });

    describe('EDGE CASE: Crossing month boundary (Jan 31 -> Feb 1)', () => {
      it('THEN should handle month transition correctly', () => {
        // GIVEN
        const range: DateRangeUTC = {
          startMillis: EpochMillis.parseIso8601('2025-01-31T10:00:00Z')!,
          endMillis: EpochMillis.parseIso8601('2025-02-01T14:00:00Z')!,
        };

        // WHEN
        const result = DateCalculator.calculateDateStringsInRange(range);

        // THEN
        expect(result).toHaveLength(2);
        expect(result[0].formattedString).toBe('2025_01_31');
        expect(result[0].year).toBe(2025);
        expect(result[0].month).toBe(1);
        expect(result[0].day).toBe(31);
        expect(result[1].formattedString).toBe('2025_02_01');
        expect(result[1].year).toBe(2025);
        expect(result[1].month).toBe(2);
        expect(result[1].day).toBe(1);
      });
    });

    describe('EDGE CASE: Crossing month boundary (Apr 30 -> May 1)', () => {
      it('THEN should handle 30-day month transition', () => {
        // GIVEN
        const range: DateRangeUTC = {
          startMillis: EpochMillis.parseIso8601('2025-04-30T10:00:00Z')!,
          endMillis: EpochMillis.parseIso8601('2025-05-01T14:00:00Z')!,
        };

        // WHEN
        const result = DateCalculator.calculateDateStringsInRange(range);

        // THEN
        expect(result).toHaveLength(2);
        expect(result[0].formattedString).toBe('2025_04_30');
        expect(result[1].formattedString).toBe('2025_05_01');
      });
    });

    describe('EDGE CASE: Crossing year boundary (Dec 31 -> Jan 1)', () => {
      it('THEN should handle year transition correctly', () => {
        // GIVEN
        const range: DateRangeUTC = {
          startMillis: EpochMillis.parseIso8601('2024-12-31T10:00:00Z')!,
          endMillis: EpochMillis.parseIso8601('2025-01-01T14:00:00Z')!,
        };

        // WHEN
        const result = DateCalculator.calculateDateStringsInRange(range);

        // THEN
        expect(result).toHaveLength(2);
        expect(result[0].formattedString).toBe('2024_12_31');
        expect(result[0].year).toBe(2024);
        expect(result[0].month).toBe(12);
        expect(result[0].day).toBe(31);
        expect(result[1].formattedString).toBe('2025_01_01');
        expect(result[1].year).toBe(2025);
        expect(result[1].month).toBe(1);
        expect(result[1].day).toBe(1);
      });
    });

    describe('EDGE CASE: Leap year February (Feb 28 -> Mar 1 in leap year)', () => {
      it('THEN should include Feb 29', () => {
        // GIVEN - 2024 is a leap year
        const range: DateRangeUTC = {
          startMillis: EpochMillis.parseIso8601('2024-02-28T10:00:00Z')!,
          endMillis: EpochMillis.parseIso8601('2024-03-01T14:00:00Z')!,
        };

        // WHEN
        const result = DateCalculator.calculateDateStringsInRange(range);

        // THEN
        expect(result).toHaveLength(3);
        expect(result[0].formattedString).toBe('2024_02_28');
        expect(result[1].formattedString).toBe('2024_02_29');
        expect(result[1].year).toBe(2024);
        expect(result[1].month).toBe(2);
        expect(result[1].day).toBe(29);
        expect(result[2].formattedString).toBe('2024_03_01');
      });
    });

    describe('EDGE CASE: Non-leap year February (Feb 28 -> Mar 1)', () => {
      it('THEN should NOT include Feb 29', () => {
        // GIVEN - 2025 is NOT a leap year
        const range: DateRangeUTC = {
          startMillis: EpochMillis.parseIso8601('2025-02-28T10:00:00Z')!,
          endMillis: EpochMillis.parseIso8601('2025-03-01T14:00:00Z')!,
        };

        // WHEN
        const result = DateCalculator.calculateDateStringsInRange(range);

        // THEN
        expect(result).toHaveLength(2);
        expect(result[0].formattedString).toBe('2025_02_28');
        expect(result[1].formattedString).toBe('2025_03_01');
        // No Feb 29
      });
    });

    describe('EDGE CASE: Multi-month range', () => {
      it('THEN should include all intermediate dates', () => {
        // GIVEN
        const range: DateRangeUTC = {
          startMillis: EpochMillis.parseIso8601('2025-01-30T00:00:00Z')!,
          endMillis: EpochMillis.parseIso8601('2025-03-02T23:59:59Z')!,
        };

        // WHEN
        const result = DateCalculator.calculateDateStringsInRange(range);

        // THEN
        // Jan 30, 31 (2 days) + Feb 1-28 (28 days) + Mar 1, 2 (2 days) = 32 days
        expect(result).toHaveLength(32);
        expect(result[0].formattedString).toBe('2025_01_30');
        expect(result[1].formattedString).toBe('2025_01_31');
        expect(result[2].formattedString).toBe('2025_02_01');
        expect(result[29].formattedString).toBe('2025_02_28');
        expect(result[30].formattedString).toBe('2025_03_01');
        expect(result[31].formattedString).toBe('2025_03_02');
      });
    });

    describe('EDGE CASE: Range starts at midnight', () => {
      it('THEN should include the start date', () => {
        // GIVEN
        const range: DateRangeUTC = {
          startMillis: EpochMillis.parseIso8601('2025-11-14T00:00:00.000Z')!,
          endMillis: EpochMillis.parseIso8601('2025-11-14T23:59:59.999Z')!,
        };

        // WHEN
        const result = DateCalculator.calculateDateStringsInRange(range);

        // THEN
        expect(result).toHaveLength(1);
        expect(result[0].formattedString).toBe('2025_11_14');
      });
    });

    describe('EDGE CASE: Range ends just before midnight', () => {
      it('THEN should NOT include the next day', () => {
        // GIVEN
        const range: DateRangeUTC = {
          startMillis: EpochMillis.parseIso8601('2025-11-14T00:00:00Z')!,
          endMillis: EpochMillis.parseIso8601('2025-11-14T23:59:59.999Z')!,
        };

        // WHEN
        const result = DateCalculator.calculateDateStringsInRange(range);

        // THEN
        expect(result).toHaveLength(1);
        expect(result[0].formattedString).toBe('2025_11_14');
      });
    });

    describe('EDGE CASE: Range spans exactly midnight', () => {
      it('THEN should include both days', () => {
        // GIVEN
        const range: DateRangeUTC = {
          startMillis: EpochMillis.parseIso8601('2025-11-14T23:59:59.999Z')!,
          endMillis: EpochMillis.parseIso8601('2025-11-15T00:00:00.001Z')!,
        };

        // WHEN
        const result = DateCalculator.calculateDateStringsInRange(range);

        // THEN
        expect(result).toHaveLength(2);
        expect(result[0].formattedString).toBe('2025_11_14');
        expect(result[1].formattedString).toBe('2025_11_15');
      });
    });

    describe('GIVEN result is returned', () => {
      it('THEN should be immutable', () => {
        // GIVEN
        const range: DateRangeUTC = {
          startMillis: EpochMillis.parseIso8601('2025-11-14T00:00:00Z')!,
          endMillis: EpochMillis.parseIso8601('2025-11-15T00:00:00Z')!,
        };

        // WHEN
        const result = DateCalculator.calculateDateStringsInRange(range);

        // THEN
        expect(Object.isFrozen(result)).toBe(true);
      });
    });
  });
});
