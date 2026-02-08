import { describe, it, expect } from 'vitest';
import { SinceTimeFilter } from './SinceTimeFilter';
import { PredefinedTimeFilterStringUtil } from './PredefinedTimeFilterStringUtil';

describe('PredefinedTimeFilterStringUtil', () => {
  const util = new PredefinedTimeFilterStringUtil();

  describe('getCommandSuffix', () => {
    it('getCommandSuffix - should handle all PredefinedTimeFilter values without using "unknown" word', () => {
      // Get all enum values
      const allFilters = Object.values(SinceTimeFilter);

      for (const filter of allFilters) {
        const result = util.getCommandSuffix(filter);

        // Ensure the result doesn't contain "unknown"
        expect(result.toLowerCase()).not.toContain('unknown');

        // Ensure the result is not empty
        expect(result.trim()).not.toBe('');
      }
    });
  });

  describe('getSinceDisplayName', () => {
    it('getSinceDisplayName - should handle all PredefinedTimeFilter values without using "unknown" word', () => {
      const filterTypes: Array<'updated' | 'visited'> = ['updated', 'visited'];

      // Get all enum values
      const allFilters = Object.values(SinceTimeFilter);

      for (const filterType of filterTypes) {
        for (const filter of allFilters) {
          const result = util.getSinceDisplayNameSuffix(filter, filterType);

          // Ensure the result doesn't contain "unknown"
          expect(result.toLowerCase()).not.toContain('unknown');

          // Ensure the result contains the filter type
          expect(result).toContain(filterType);

          // Ensure the result is not empty
          expect(result.trim()).not.toBe('');
        }
      }
    });

    it('should return expected display names for specific filters', () => {
      expect(util.getSinceDisplayNameSuffix(SinceTimeFilter.SINCE_1_HOUR_AGO, 'updated')).toBe(
        'updated since 1 hour ago'
      );

      expect(util.getSinceDisplayNameSuffix(SinceTimeFilter.SINCE_TODAY, 'visited')).toBe('visited since today');

      expect(util.getSinceDisplayNameSuffix(SinceTimeFilter.SINCE_1_YEAR_AGO, 'updated')).toBe(
        'updated since 1 year ago'
      );
    });

    it('should handle both "updated" and "visited" filter types correctly', () => {
      const result1 = util.getSinceDisplayNameSuffix(SinceTimeFilter.SINCE_TODAY, 'updated');
      const result2 = util.getSinceDisplayNameSuffix(SinceTimeFilter.SINCE_TODAY, 'visited');

      expect(result1).toBe('updated since today');
      expect(result2).toBe('visited since today');
    });

    it('should ensure all enum values are covered in switch statement', () => {
      // This test ensures exhaustive coverage by checking that no enum value
      // falls through to the default case (which contains "unknown")
      const allFilters = Object.values(SinceTimeFilter);

      for (const filter of allFilters) {
        const result = util.getSinceDisplayNameSuffix(filter, 'updated');
        expect(result).not.toContain('unknown time filter');
      }
    });
  });
});
