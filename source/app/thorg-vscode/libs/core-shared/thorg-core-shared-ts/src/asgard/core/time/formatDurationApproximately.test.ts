import { describe, it, expect } from 'vitest';
import { formatDurationApproximately } from './formatDurationApproximately';

describe('formatDurationApproximately', () => {
  describe('zero and near-zero durations', () => {
    it('should return 1 minute for 0 milliseconds', () => {
      // GIVEN: zero duration
      const durationMillis = 0;

      // WHEN: formatting the duration
      const actual = formatDurationApproximately(durationMillis);

      // THEN: should return minimum of 1 minute
      expect(actual).toBe('approximately 1 minute');
    });

    it('should return 1 minute for 20 seconds', () => {
      // GIVEN: 20 seconds (below rounding threshold)
      const durationMillis = 20 * 1000;

      // WHEN: formatting the duration
      const actual = formatDurationApproximately(durationMillis);

      // THEN: should round to 1 minute (enforces minimum)
      expect(actual).toBe('approximately 1 minute');
    });

    it('should return 1 minute for 29 seconds', () => {
      // GIVEN: 29 seconds (just below 30-second rounding threshold)
      const durationMillis = 29 * 1000;

      // WHEN: formatting the duration
      const actual = formatDurationApproximately(durationMillis);

      // THEN: should round down to 0, then enforce 1 minute minimum
      expect(actual).toBe('approximately 1 minute');
    });

    it('should return 1 minute for 30 seconds', () => {
      // GIVEN: exactly 30 seconds (at rounding threshold)
      const durationMillis = 30 * 1000;

      // WHEN: formatting the duration
      const actual = formatDurationApproximately(durationMillis);

      // THEN: should round to 1 minute
      expect(actual).toBe('approximately 1 minute');
    });
  });

  describe('minute-level rounding', () => {
    it('should round 7 minutes 29 seconds down to 7 minutes', () => {
      // GIVEN: 7 minutes 29 seconds
      const durationMillis = 7 * 60 * 1000 + 29 * 1000;

      // WHEN: formatting the duration
      const actual = formatDurationApproximately(durationMillis);

      // THEN: should round down to 7 minutes
      expect(actual).toBe('approximately 7 minutes');
    });

    it('should round 7 minutes 30 seconds up to 8 minutes', () => {
      // GIVEN: 7 minutes 30 seconds (at rounding threshold)
      const durationMillis = 7 * 60 * 1000 + 30 * 1000;

      // WHEN: formatting the duration
      const actual = formatDurationApproximately(durationMillis);

      // THEN: should round up to 8 minutes
      expect(actual).toBe('approximately 8 minutes');
    });

    it('should round 7 minutes 31 seconds up to 8 minutes', () => {
      // GIVEN: 7 minutes 31 seconds
      const durationMillis = 7 * 60 * 1000 + 31 * 1000;

      // WHEN: formatting the duration
      const actual = formatDurationApproximately(durationMillis);

      // THEN: should round up to 8 minutes
      expect(actual).toBe('approximately 8 minutes');
    });
  });

  describe('hour transition boundaries', () => {
    it('should round 59 minutes 29 seconds down to 59 minutes', () => {
      // GIVEN: 59 minutes 29 seconds (just before hour threshold)
      const durationMillis = 59 * 60 * 1000 + 29 * 1000;

      // WHEN: formatting the duration
      const actual = formatDurationApproximately(durationMillis);

      // THEN: should stay in minute-only format
      expect(actual).toBe('approximately 59 minutes');
    });

    it('should round 59 minutes 30 seconds up to 1 hour 0 minutes', () => {
      // GIVEN: 59 minutes 30 seconds (rounds to 1 hour)
      const durationMillis = 59 * 60 * 1000 + 30 * 1000;

      // WHEN: formatting the duration
      const actual = formatDurationApproximately(durationMillis);

      // THEN: should switch to hour format
      expect(actual).toBe('approximately 1 hour 0 minutes');
    });

    it('should round 1 hour 0 minutes 29 seconds down to 1 hour 0 minutes', () => {
      // GIVEN: 1 hour 0 minutes 29 seconds
      const durationMillis = 1 * 60 * 60 * 1000 + 0 * 60 * 1000 + 29 * 1000;

      // WHEN: formatting the duration
      const actual = formatDurationApproximately(durationMillis);

      // THEN: should round down to 1 hour 0 minutes
      expect(actual).toBe('approximately 1 hour 0 minutes');
    });

    it('should round 1 hour 0 minutes 30 seconds up to 1 hour 1 minute', () => {
      // GIVEN: 1 hour 0 minutes 30 seconds
      const durationMillis = 1 * 60 * 60 * 1000 + 0 * 60 * 1000 + 30 * 1000;

      // WHEN: formatting the duration
      const actual = formatDurationApproximately(durationMillis);

      // THEN: should round up to 1 hour 1 minute
      expect(actual).toBe('approximately 1 hour 1 minute');
    });
  });

  describe('hours with zero minutes', () => {
    it('should format 1 hour 0 minutes correctly with singular hour (exact)', () => {
      // GIVEN: exactly 1 hour
      const durationMillis = 1 * 60 * 60 * 1000;

      // WHEN: formatting the duration
      const actual = formatDurationApproximately(durationMillis);

      // THEN: should use singular "hour" and plural "minutes", no "approximately" (exact)
      expect(actual).toBe('1 hour 0 minutes');
    });

    it('should format 2 hours 0 minutes correctly with plural hours (exact)', () => {
      // GIVEN: exactly 2 hours
      const durationMillis = 2 * 60 * 60 * 1000;

      // WHEN: formatting the duration
      const actual = formatDurationApproximately(durationMillis);

      // THEN: should use plural "hours" and plural "minutes", no "approximately" (exact)
      expect(actual).toBe('2 hours 0 minutes');
    });
  });

  describe('hours with non-zero minutes', () => {
    it('should format 2 hours 15 minutes 30 seconds correctly (approximate)', () => {
      // GIVEN: 2 hours 15 minutes 30 seconds
      const durationMillis = 2 * 60 * 60 * 1000 + 15 * 60 * 1000 + 30 * 1000;

      // WHEN: formatting the duration
      const actual = formatDurationApproximately(durationMillis);

      // THEN: should round up to 2 hours 16 minutes (approximate)
      expect(actual).toBe('approximately 2 hours 16 minutes');
    });

    it('should format 3 hours 45 minutes correctly (exact)', () => {
      // GIVEN: 3 hours 45 minutes exactly
      const durationMillis = 3 * 60 * 60 * 1000 + 45 * 60 * 1000;

      // WHEN: formatting the duration
      const actual = formatDurationApproximately(durationMillis);

      // THEN: should format with plural hours and minutes, no "approximately" (exact)
      expect(actual).toBe('3 hours 45 minutes');
    });
  });

  describe('singular vs plural handling', () => {
    it('should use singular "minute" for 1 minute (exact)', () => {
      // GIVEN: exactly 1 minute
      const durationMillis = 1 * 60 * 1000;

      // WHEN: formatting the duration
      const actual = formatDurationApproximately(durationMillis);

      // THEN: should use singular form, no "approximately" (exact)
      expect(actual).toBe('1 minute');
    });

    it('should use plural "minutes" for 2 minutes (exact)', () => {
      // GIVEN: exactly 2 minutes
      const durationMillis = 2 * 60 * 1000;

      // WHEN: formatting the duration
      const actual = formatDurationApproximately(durationMillis);

      // THEN: should use plural form, no "approximately" (exact)
      expect(actual).toBe('2 minutes');
    });

    it('should use singular "hour" with singular "minute" for 1 hour 1 minute (exact)', () => {
      // GIVEN: 1 hour 1 minute
      const durationMillis = 1 * 60 * 60 * 1000 + 1 * 60 * 1000;

      // WHEN: formatting the duration
      const actual = formatDurationApproximately(durationMillis);

      // THEN: should use both singular forms, no "approximately" (exact)
      expect(actual).toBe('1 hour 1 minute');
    });

    it('should use plural "hours" with plural "minutes" for 2 hours 2 minutes (exact)', () => {
      // GIVEN: 2 hours 2 minutes
      const durationMillis = 2 * 60 * 60 * 1000 + 2 * 60 * 1000;

      // WHEN: formatting the duration
      const actual = formatDurationApproximately(durationMillis);

      // THEN: should use both plural forms, no "approximately" (exact)
      expect(actual).toBe('2 hours 2 minutes');
    });
  });

  describe('long durations', () => {
    it('should handle 23 hours 59 minutes 30 seconds (approximate)', () => {
      // GIVEN: almost a full day (rounds to 24 hours)
      const durationMillis = 23 * 60 * 60 * 1000 + 59 * 60 * 1000 + 30 * 1000;

      // WHEN: formatting the duration
      const actual = formatDurationApproximately(durationMillis);

      // THEN: should round to 24 hours 0 minutes (approximate)
      expect(actual).toBe('approximately 24 hours 0 minutes');
    });

    it('should handle multiple days duration (exact)', () => {
      // GIVEN: 50 hours (2 days + 2 hours)
      const durationMillis = 50 * 60 * 60 * 1000;

      // WHEN: formatting the duration
      const actual = formatDurationApproximately(durationMillis);

      // THEN: should format as hours, no "approximately" (exact)
      expect(actual).toBe('50 hours 0 minutes');
    });

    it('should handle 100 hours 30 minutes (exact)', () => {
      // GIVEN: over 4 days duration
      const durationMillis = 100 * 60 * 60 * 1000 + 30 * 60 * 1000;

      // WHEN: formatting the duration
      const actual = formatDurationApproximately(durationMillis);

      // THEN: should format with large hour count, no "approximately" (exact)
      expect(actual).toBe('100 hours 30 minutes');
    });
  });

  describe('edge cases with milliseconds', () => {
    it('should handle 500 milliseconds correctly', () => {
      // GIVEN: exactly 500ms (at rounding threshold)
      const durationMillis = 500;

      // WHEN: formatting the duration
      const actual = formatDurationApproximately(durationMillis);

      // THEN: should round up to 1 second, then enforce 1 minute minimum
      expect(actual).toBe('approximately 1 minute');
    });

    it('should handle 499 milliseconds correctly', () => {
      // GIVEN: 499ms (just below rounding threshold)
      const durationMillis = 499;

      // WHEN: formatting the duration
      const actual = formatDurationApproximately(durationMillis);

      // THEN: should round down to 0 seconds, then enforce 1 minute minimum
      expect(actual).toBe('approximately 1 minute');
    });
  });

  describe('exact vs approximate distinction', () => {
    describe('exact durations (no "approximately")', () => {
      it('should NOT include "approximately" for exact 1 minute', () => {
        // GIVEN: exactly 60,000 milliseconds (1 minute)
        const durationMillis = 60_000;

        // WHEN: formatting the duration
        const actual = formatDurationApproximately(durationMillis);

        // THEN: should return exact duration without "approximately"
        expect(actual).toBe('1 minute');
      });

      it('should NOT include "approximately" for exact 5 minutes', () => {
        // GIVEN: exactly 300,000 milliseconds (5 minutes)
        const durationMillis = 5 * 60 * 1000;

        // WHEN: formatting the duration
        const actual = formatDurationApproximately(durationMillis);

        // THEN: should return exact duration without "approximately"
        expect(actual).toBe('5 minutes');
      });

      it('should NOT include "approximately" for exact 1 hour', () => {
        // GIVEN: exactly 3,600,000 milliseconds (1 hour)
        const durationMillis = 3_600_000;

        // WHEN: formatting the duration
        const actual = formatDurationApproximately(durationMillis);

        // THEN: should return exact duration without "approximately"
        expect(actual).toBe('1 hour 0 minutes');
      });

      it('should NOT include "approximately" for exact 2 hours 30 minutes', () => {
        // GIVEN: exactly 2 hours 30 minutes in milliseconds
        const durationMillis = 2 * 60 * 60 * 1000 + 30 * 60 * 1000;

        // WHEN: formatting the duration
        const actual = formatDurationApproximately(durationMillis);

        // THEN: should return exact duration without "approximately"
        expect(actual).toBe('2 hours 30 minutes');
      });
    });

    describe('approximate durations (with "approximately")', () => {
      it('should include "approximately" when rounding up from 1.5 minutes', () => {
        // GIVEN: 1 minute 30 seconds (rounds up to 2 minutes)
        const durationMillis = 90_000;

        // WHEN: formatting the duration
        const actual = formatDurationApproximately(durationMillis);

        // THEN: should include "approximately" since rounding occurred
        expect(actual).toBe('approximately 2 minutes');
      });

      it('should include "approximately" when rounding down from 1 minute 29 seconds', () => {
        // GIVEN: 1 minute 29 seconds (rounds down to 1 minute)
        const durationMillis = 89_000;

        // WHEN: formatting the duration
        const actual = formatDurationApproximately(durationMillis);

        // THEN: should include "approximately" since data was lost
        expect(actual).toBe('approximately 1 minute');
      });

      it('should include "approximately" for 0 milliseconds (minimum enforced)', () => {
        // GIVEN: 0 milliseconds (minimum 1 minute enforced)
        const durationMillis = 0;

        // WHEN: formatting the duration
        const actual = formatDurationApproximately(durationMillis);

        // THEN: should include "approximately" since 0 != 60000
        expect(actual).toBe('approximately 1 minute');
      });

      it('should include "approximately" when rounding from 1 hour 15 seconds', () => {
        // GIVEN: 1 hour 15 seconds (rounds to 1 hour 0 minutes)
        const durationMillis = 1 * 60 * 60 * 1000 + 15 * 1000;

        // WHEN: formatting the duration
        const actual = formatDurationApproximately(durationMillis);

        // THEN: should include "approximately" since seconds were lost
        expect(actual).toBe('approximately 1 hour 0 minutes');
      });

      it('should include "approximately" when rounding up from 1 hour 30 seconds', () => {
        // GIVEN: 1 hour 30 seconds (rounds up to 1 hour 1 minute)
        const durationMillis = 1 * 60 * 60 * 1000 + 30 * 1000;

        // WHEN: formatting the duration
        const actual = formatDurationApproximately(durationMillis);

        // THEN: should include "approximately" since rounding occurred
        expect(actual).toBe('approximately 1 hour 1 minute');
      });
    });
  });
});
