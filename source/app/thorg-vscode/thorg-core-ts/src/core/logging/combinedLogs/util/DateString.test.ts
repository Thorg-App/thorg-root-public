import { describe, it, expect } from 'vitest';
import { DateString } from './DateString';
import { EpochMillis } from '../data/EpochMillis';
import { ValType } from '@thorg/core-shared';

describe('DateString', () => {
  describe('fromComponents', () => {
    describe('GIVEN valid year, month, day', () => {
      it('THEN should create DateString', () => {
        // WHEN
        const result = DateString.fromComponents(2025, 11, 14);

        // THEN
        expect(result.year).toBe(2025);
        expect(result.month).toBe(11);
        expect(result.day).toBe(14);
      });
    });

    describe('GIVEN invalid year (too low)', () => {
      it('THEN should throw error', () => {
        // WHEN/THEN
        expect(() => DateString.fromComponents(1969, 1, 1)).toThrow('Invalid year');
      });
    });

    describe('GIVEN invalid year (too high)', () => {
      it('THEN should throw error', () => {
        // WHEN/THEN
        expect(() => DateString.fromComponents(10000, 1, 1)).toThrow('Invalid year');
      });
    });

    describe('GIVEN invalid month (zero)', () => {
      it('THEN should throw error', () => {
        // WHEN/THEN
        expect(() => DateString.fromComponents(2025, 0, 1)).toThrow('Invalid month');
      });
    });

    describe('GIVEN invalid month (13)', () => {
      it('THEN should throw error', () => {
        // WHEN/THEN
        expect(() => DateString.fromComponents(2025, 13, 1)).toThrow('Invalid month');
      });
    });

    describe('GIVEN invalid day (zero)', () => {
      it('THEN should throw error', () => {
        // WHEN/THEN
        expect(() => DateString.fromComponents(2025, 1, 0)).toThrow('Invalid day');
      });
    });

    describe('GIVEN invalid day (32)', () => {
      it('THEN should throw error', () => {
        // WHEN/THEN
        expect(() => DateString.fromComponents(2025, 1, 32)).toThrow('Invalid day');
      });
    });
  });

  describe('fromEpochMillis', () => {
    describe('GIVEN a timestamp', () => {
      it('THEN should extract UTC date components', () => {
        // GIVEN
        const timestamp = EpochMillis.parseIso8601('2025-11-14T15:30:45Z')!;

        // WHEN
        const result = DateString.fromEpochMillis(timestamp);

        // THEN
        expect(result.year).toBe(2025);
        expect(result.month).toBe(11);
        expect(result.day).toBe(14);
      });
    });

    describe('GIVEN midnight timestamp', () => {
      it('THEN should use correct date', () => {
        // GIVEN
        const timestamp = EpochMillis.parseIso8601('2025-11-14T00:00:00Z')!;

        // WHEN
        const result = DateString.fromEpochMillis(timestamp);

        // THEN
        expect(result.year).toBe(2025);
        expect(result.month).toBe(11);
        expect(result.day).toBe(14);
      });
    });

    describe('GIVEN almost-midnight timestamp', () => {
      it('THEN should use correct date (not next day)', () => {
        // GIVEN
        const timestamp = EpochMillis.parseIso8601('2025-11-14T23:59:59.999Z')!;

        // WHEN
        const result = DateString.fromEpochMillis(timestamp);

        // THEN
        expect(result.year).toBe(2025);
        expect(result.month).toBe(11);
        expect(result.day).toBe(14);
      });
    });
  });

  describe('fromDate', () => {
    describe('GIVEN a Date object', () => {
      it('THEN should extract UTC date components', () => {
        // GIVEN
        const date = new Date('2025-11-14T15:30:45Z');

        // WHEN
        const result = DateString.fromDate(date);

        // THEN
        expect(result.year).toBe(2025);
        expect(result.month).toBe(11);
        expect(result.day).toBe(14);
      });
    });
  });

  describe('parse', () => {
    describe('GIVEN a valid formatted string', () => {
      it('THEN should parse to DateString', () => {
        // GIVEN
        const formatted = '2025_11_14';

        // WHEN
        const result = DateString.parse(formatted);

        // THEN
        expect(result).toBeDefined();
        expect(result!.year).toBe(2025);
        expect(result!.month).toBe(11);
        expect(result!.day).toBe(14);
      });
    });

    describe('GIVEN invalid format (wrong separator)', () => {
      it('THEN should return undefined', () => {
        // WHEN
        const result = DateString.parse('2025-11-14');

        // THEN
        expect(result).toBeUndefined();
      });
    });

    describe('GIVEN invalid format (no separators)', () => {
      it('THEN should return undefined', () => {
        // WHEN
        const result = DateString.parse('20251114');

        // THEN
        expect(result).toBeUndefined();
      });
    });

    describe('GIVEN invalid components (month 13)', () => {
      it('THEN should return undefined', () => {
        // WHEN
        const result = DateString.parse('2025_13_01');

        // THEN
        expect(result).toBeUndefined();
      });
    });
  });

  describe('formattedString', () => {
    describe('GIVEN a DateString', () => {
      it('THEN should return YYYY_MM_DD format', () => {
        // GIVEN
        const dateString = DateString.fromComponents(2025, 11, 14);

        // WHEN
        const result = dateString.formattedString;

        // THEN
        expect(result).toBe('2025_11_14');
      });
    });

    describe('GIVEN single-digit month and day', () => {
      it('THEN should pad with zeros', () => {
        // GIVEN
        const dateString = DateString.fromComponents(2025, 1, 5);

        // WHEN
        const result = dateString.formattedString;

        // THEN
        expect(result).toBe('2025_01_05');
      });
    });
  });

  describe('toDateAtStartOfDay', () => {
    describe('GIVEN a DateString', () => {
      it('THEN should return Date at midnight UTC', () => {
        // GIVEN
        const dateString = DateString.fromComponents(2025, 11, 14);

        // WHEN
        const result = dateString.toDateAtStartOfDay();

        // THEN
        expect(result.toISOString()).toBe('2025-11-14T00:00:00.000Z');
        expect(result.getUTCHours()).toBe(0);
        expect(result.getUTCMinutes()).toBe(0);
        expect(result.getUTCSeconds()).toBe(0);
        expect(result.getUTCMilliseconds()).toBe(0);
      });
    });
  });

  describe('toVal', () => {
    describe('GIVEN a DateString and description', () => {
      it('THEN should create Val with DATE_STRING_YYYY_MM_DD type', () => {
        // GIVEN
        const dateString = DateString.fromComponents(2025, 11, 14);
        const description = 'log-date';

        // WHEN
        const result = dateString.toVal(description);

        // THEN
        expect(result.value).toBe('2025_11_14');
        expect(result.valType).toBe(ValType.DATE_STRING_YYYY_MM_DD);
        expect(result.description).toBe(description);
      });
    });
  });

  describe('equals', () => {
    describe('GIVEN two equal DateStrings', () => {
      it('THEN should return true', () => {
        // GIVEN
        const date1 = DateString.fromComponents(2025, 11, 14);
        const date2 = DateString.fromComponents(2025, 11, 14);

        // WHEN
        const result = date1.equals(date2);

        // THEN
        expect(result).toBe(true);
      });
    });

    describe('GIVEN different years', () => {
      it('THEN should return false', () => {
        // GIVEN
        const date1 = DateString.fromComponents(2025, 11, 14);
        const date2 = DateString.fromComponents(2024, 11, 14);

        // WHEN
        const result = date1.equals(date2);

        // THEN
        expect(result).toBe(false);
      });
    });

    describe('GIVEN different months', () => {
      it('THEN should return false', () => {
        // GIVEN
        const date1 = DateString.fromComponents(2025, 11, 14);
        const date2 = DateString.fromComponents(2025, 10, 14);

        // WHEN
        const result = date1.equals(date2);

        // THEN
        expect(result).toBe(false);
      });
    });

    describe('GIVEN different days', () => {
      it('THEN should return false', () => {
        // GIVEN
        const date1 = DateString.fromComponents(2025, 11, 14);
        const date2 = DateString.fromComponents(2025, 11, 15);

        // WHEN
        const result = date1.equals(date2);

        // THEN
        expect(result).toBe(false);
      });
    });
  });

  describe('isBefore', () => {
    describe('GIVEN date1 before date2 (different years)', () => {
      it('THEN should return true', () => {
        // GIVEN
        const date1 = DateString.fromComponents(2024, 11, 14);
        const date2 = DateString.fromComponents(2025, 11, 14);

        // WHEN
        const result = date1.isBefore(date2);

        // THEN
        expect(result).toBe(true);
      });
    });

    describe('GIVEN date1 before date2 (different months)', () => {
      it('THEN should return true', () => {
        // GIVEN
        const date1 = DateString.fromComponents(2025, 10, 14);
        const date2 = DateString.fromComponents(2025, 11, 14);

        // WHEN
        const result = date1.isBefore(date2);

        // THEN
        expect(result).toBe(true);
      });
    });

    describe('GIVEN date1 before date2 (different days)', () => {
      it('THEN should return true', () => {
        // GIVEN
        const date1 = DateString.fromComponents(2025, 11, 13);
        const date2 = DateString.fromComponents(2025, 11, 14);

        // WHEN
        const result = date1.isBefore(date2);

        // THEN
        expect(result).toBe(true);
      });
    });

    describe('GIVEN equal dates', () => {
      it('THEN should return false', () => {
        // GIVEN
        const date1 = DateString.fromComponents(2025, 11, 14);
        const date2 = DateString.fromComponents(2025, 11, 14);

        // WHEN
        const result = date1.isBefore(date2);

        // THEN
        expect(result).toBe(false);
      });
    });

    describe('GIVEN date1 after date2', () => {
      it('THEN should return false', () => {
        // GIVEN
        const date1 = DateString.fromComponents(2025, 11, 15);
        const date2 = DateString.fromComponents(2025, 11, 14);

        // WHEN
        const result = date1.isBefore(date2);

        // THEN
        expect(result).toBe(false);
      });
    });
  });

  describe('isAfter', () => {
    describe('GIVEN date1 after date2 (different years)', () => {
      it('THEN should return true', () => {
        // GIVEN
        const date1 = DateString.fromComponents(2026, 11, 14);
        const date2 = DateString.fromComponents(2025, 11, 14);

        // WHEN
        const result = date1.isAfter(date2);

        // THEN
        expect(result).toBe(true);
      });
    });

    describe('GIVEN date1 after date2 (different months)', () => {
      it('THEN should return true', () => {
        // GIVEN
        const date1 = DateString.fromComponents(2025, 12, 14);
        const date2 = DateString.fromComponents(2025, 11, 14);

        // WHEN
        const result = date1.isAfter(date2);

        // THEN
        expect(result).toBe(true);
      });
    });

    describe('GIVEN date1 after date2 (different days)', () => {
      it('THEN should return true', () => {
        // GIVEN
        const date1 = DateString.fromComponents(2025, 11, 15);
        const date2 = DateString.fromComponents(2025, 11, 14);

        // WHEN
        const result = date1.isAfter(date2);

        // THEN
        expect(result).toBe(true);
      });
    });

    describe('GIVEN equal dates', () => {
      it('THEN should return false', () => {
        // GIVEN
        const date1 = DateString.fromComponents(2025, 11, 14);
        const date2 = DateString.fromComponents(2025, 11, 14);

        // WHEN
        const result = date1.isAfter(date2);

        // THEN
        expect(result).toBe(false);
      });
    });
  });

  describe('toString', () => {
    describe('GIVEN a DateString', () => {
      it('THEN should return string representation', () => {
        // GIVEN
        const dateString = DateString.fromComponents(2025, 11, 14);

        // WHEN
        const result = dateString.toString();

        // THEN
        expect(result).toBe('DateString(2025_11_14)');
      });
    });
  });
});
