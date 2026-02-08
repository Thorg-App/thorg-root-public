import { describe, it, expect } from 'vitest';
import { DateRangeUTC, isValidDateRange } from './DateRangeUTC';
import { EpochMillis } from './EpochMillis';

describe('DateRangeUTC', () => {
  describe('isValidDateRange', () => {
    describe('GIVEN a valid date range where end >= start', () => {
      it('THEN should return true', () => {
        // GIVEN
        const range: DateRangeUTC = {
          startMillis: EpochMillis.parseIso8601('2025-11-14T10:00:00Z')!,
          endMillis: EpochMillis.parseIso8601('2025-11-14T14:00:00Z')!,
        };

        // WHEN
        const result = isValidDateRange(range);

        // THEN
        expect(result).toBe(true);
      });
    });

    describe('GIVEN a date range where end equals start', () => {
      it('THEN should return true (single instant is valid)', () => {
        // GIVEN
        const timestamp = EpochMillis.parseIso8601('2025-11-14T10:00:00Z')!;
        const range: DateRangeUTC = {
          startMillis: timestamp,
          endMillis: timestamp,
        };

        // WHEN
        const result = isValidDateRange(range);

        // THEN
        expect(result).toBe(true);
      });
    });

    describe('GIVEN an invalid date range where end < start', () => {
      it('THEN should return false', () => {
        // GIVEN
        const range: DateRangeUTC = {
          startMillis: EpochMillis.parseIso8601('2025-11-14T14:00:00Z')!,
          endMillis: EpochMillis.parseIso8601('2025-11-14T10:00:00Z')!,
        };

        // WHEN
        const result = isValidDateRange(range);

        // THEN
        expect(result).toBe(false);
      });
    });
  });
});
