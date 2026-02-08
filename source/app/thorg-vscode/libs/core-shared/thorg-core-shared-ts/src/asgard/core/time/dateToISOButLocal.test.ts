import { describe, it, expect, beforeAll, afterAll } from 'vitest';
import { dateToISOButLocal } from './dateToISOButLocal';

describe('dateToISOButLocal', () => {
  const originalTZ = process.env.TZ;

  beforeAll(() => {
    // Force Los Angeles timezone (PST/PDT)
    process.env.TZ = 'America/Los_Angeles';
  });

  afterAll(() => {
    // Restore original timezone
    process.env.TZ = originalTZ;
  });

  it('should format date correctly in PST (winter)', () => {
    // GIVEN: a date in winter (PST = UTC-8)
    const date = new Date('2025-01-15T14:30:45.123Z');

    // WHEN: converting to ISO with local timezone
    const actual = dateToISOButLocal(date);

    // THEN: should be 8 hours behind UTC
    expect(actual).toBe('2025-01-15T06:30:45.123-08:00');
  });

  it('should format date correctly in PDT (summer)', () => {
    // GIVEN: a date in summer (PDT = UTC-7)
    const date = new Date('2025-07-15T14:30:45.123Z');

    // WHEN: converting to ISO with local timezone
    const actual = dateToISOButLocal(date);

    // THEN: should be 7 hours behind UTC
    expect(actual).toBe('2025-07-15T07:30:45.123-07:00');
  });

  it('should format midnight correctly', () => {
    // GIVEN: midnight UTC in winter
    const date = new Date('2025-01-01T08:00:00.000Z');

    // WHEN: converting
    const actual = dateToISOButLocal(date);

    // THEN: should be midnight LA time
    expect(actual).toBe('2025-01-01T00:00:00.000-08:00');
  });

  it('should handle day boundary crossing', () => {
    // GIVEN: early morning UTC (still previous day in LA)
    const date = new Date('2025-03-15T05:00:00.000Z');

    // WHEN: converting
    const actual = dateToISOButLocal(date);

    // THEN: should be previous day in LA time (PDT after March 9)
    expect(actual).toBe('2025-03-14T22:00:00.000-07:00');
  });

  it('should pad single digit milliseconds', () => {
    // GIVEN: single digit milliseconds
    const date = new Date('2025-06-15T10:20:30.001Z');

    // WHEN: converting
    const actual = dateToISOButLocal(date);

    // THEN: exact match with padded milliseconds
    expect(actual).toBe('2025-06-15T03:20:30.001-07:00');
  });

  it('should pad double digit milliseconds', () => {
    // GIVEN: double digit milliseconds
    const date = new Date('2025-06-15T10:20:30.099Z');

    // WHEN: converting
    const actual = dateToISOButLocal(date);

    // THEN: exact match with padded milliseconds
    expect(actual).toBe('2025-06-15T03:20:30.099-07:00');
  });

  it('should handle leap year date', () => {
    // GIVEN: Feb 29 in leap year
    const date = new Date('2024-02-29T20:00:00.000Z');

    // WHEN: converting
    const actual = dateToISOButLocal(date);

    // THEN: exact match
    expect(actual).toBe('2024-02-29T12:00:00.000-08:00');
  });

  it('should handle epoch in LA time', () => {
    // GIVEN: Unix epoch
    const date = new Date('1970-01-01T08:00:00.000Z');

    // WHEN: converting
    const actual = dateToISOButLocal(date);

    // THEN: midnight LA time
    expect(actual).toBe('1970-01-01T00:00:00.000-08:00');
  });

  it('should handle end of year', () => {
    // GIVEN: last moment of year UTC
    const date = new Date('2025-12-31T23:59:59.999Z');

    // WHEN: converting
    const actual = dateToISOButLocal(date);

    // THEN: still in 2025 in LA time
    expect(actual).toBe('2025-12-31T15:59:59.999-08:00');
  });

  it('should handle DST transition (spring forward)', () => {
    // GIVEN: March 9, 2025 is when DST starts (2am -> 3am)
    // Before transition
    const beforeDST = new Date('2025-03-09T09:00:00.000Z'); // 1am PST
    const afterDST = new Date('2025-03-09T11:00:00.000Z'); // 4am PDT

    // WHEN: converting
    const actualBefore = dateToISOButLocal(beforeDST);
    const actualAfter = dateToISOButLocal(afterDST);

    // THEN: should show PST then PDT
    expect(actualBefore).toBe('2025-03-09T01:00:00.000-08:00');
    expect(actualAfter).toBe('2025-03-09T04:00:00.000-07:00');
  });

  it('should handle DST transition (fall back)', () => {
    // GIVEN: November 2, 2025 is when DST ends (2am -> 1am)
    const beforeDST = new Date('2025-11-02T08:00:00.000Z'); // 1am PDT
    const afterDST = new Date('2025-11-02T10:00:00.000Z'); // 2am PST

    // WHEN: converting
    const actualBefore = dateToISOButLocal(beforeDST);
    const actualAfter = dateToISOButLocal(afterDST);

    // THEN: should show PDT then PST
    expect(actualBefore).toBe('2025-11-02T01:00:00.000-07:00');
    expect(actualAfter).toBe('2025-11-02T02:00:00.000-08:00');
  });

  it('should handle invalid date by falling back to UTC', () => {
    // GIVEN: an invalid date
    const date = new Date('invalid-date-string');

    // WHEN: converting
    const actual = dateToISOButLocal(date);

    // THEN: should fall back to toISOString() which returns 'Invalid Date'
    expect(actual).toBe('Invalid Date');
  });

  it('should handle single digit day and month with padding', () => {
    // GIVEN: January 5th (single digit month and day)
    const date = new Date('2025-01-05T20:00:00.000Z');

    // WHEN: converting
    const actual = dateToISOButLocal(date);

    // THEN: should pad both month and day
    expect(actual).toBe('2025-01-05T12:00:00.000-08:00');
  });

  it('should handle pre-epoch dates', () => {
    // GIVEN: a date before Unix epoch (1960, summer = PDT)
    const date = new Date('1960-06-15T12:00:00.000Z');

    // WHEN: converting
    const actual = dateToISOButLocal(date);

    // THEN: should handle negative timestamps correctly (PDT = UTC-7 in June)
    expect(actual).toBe('1960-06-15T05:00:00.000-07:00');
  });

  it('should handle far future dates', () => {
    // GIVEN: a date far in the future
    const date = new Date('2150-12-25T18:00:00.000Z');

    // WHEN: converting
    const actual = dateToISOButLocal(date);

    // THEN: should format correctly
    expect(actual).toBe('2150-12-25T10:00:00.000-08:00');
  });

  it('should handle end of day in local time', () => {
    // GIVEN: 23:59:59.999 in LA time (corresponds to next day UTC)
    const date = new Date('2025-06-15T06:59:59.999Z'); // 23:59:59.999 PDT

    // WHEN: converting
    const actual = dateToISOButLocal(date);

    // THEN: should show local time correctly
    expect(actual).toBe('2025-06-14T23:59:59.999-07:00');
  });
});

describe('dateToISOButLocal - positive timezone offsets', () => {
  const originalTZ = process.env.TZ;

  beforeAll(() => {
    // Force Tokyo timezone (UTC+9, no DST)
    process.env.TZ = 'Asia/Tokyo';
  });

  afterAll(() => {
    process.env.TZ = originalTZ;
  });

  it('should handle positive timezone offset', () => {
    // GIVEN: a date in Tokyo timezone (UTC+9)
    const date = new Date('2025-03-15T14:30:45.123Z');

    // WHEN: converting
    const actual = dateToISOButLocal(date);

    // THEN: should be 9 hours ahead of UTC
    expect(actual).toBe('2025-03-15T23:30:45.123+09:00');
  });

  it('should handle day boundary with positive offset', () => {
    // GIVEN: late evening UTC (next day in Tokyo)
    const date = new Date('2025-03-15T20:00:00.000Z');

    // WHEN: converting
    const actual = dateToISOButLocal(date);

    // THEN: should be next day in Tokyo
    expect(actual).toBe('2025-03-16T05:00:00.000+09:00');
  });
});

describe('dateToISOButLocal - half-hour timezone offset', () => {
  const originalTZ = process.env.TZ;

  beforeAll(() => {
    // Force India timezone (UTC+5:30, no DST)
    process.env.TZ = 'Asia/Kolkata';
  });

  afterAll(() => {
    process.env.TZ = originalTZ;
  });

  it('should handle half-hour timezone offset', () => {
    // GIVEN: a date in India timezone (UTC+5:30)
    const date = new Date('2025-03-15T14:30:45.123Z');

    // WHEN: converting
    const actual = dateToISOButLocal(date);

    // THEN: should show +05:30 offset
    expect(actual).toBe('2025-03-15T20:00:45.123+05:30');
  });
});

describe('dateToISOButLocal - UTC timezone', () => {
  const originalTZ = process.env.TZ;

  beforeAll(() => {
    // Force UTC timezone
    process.env.TZ = 'UTC';
  });

  afterAll(() => {
    process.env.TZ = originalTZ;
  });

  it('should handle UTC timezone with +00:00 offset', () => {
    // GIVEN: a date in UTC
    const date = new Date('2025-03-15T14:30:45.123Z');

    // WHEN: converting
    const actual = dateToISOButLocal(date);

    // THEN: should show +00:00 offset (not -00:00)
    expect(actual).toBe('2025-03-15T14:30:45.123+00:00');
  });
});
