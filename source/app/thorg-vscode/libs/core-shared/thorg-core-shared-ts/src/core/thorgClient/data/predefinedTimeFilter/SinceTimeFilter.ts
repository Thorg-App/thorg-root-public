/**
 * Predefined time filters for date-based searches.
 * These filters are handled server-side with proper timezone and calendar-aware calculations.
 */
export enum SinceTimeFilter {
  SINCE_1_HOUR_AGO = 'SINCE_1_HOUR_AGO',
  SINCE_2_HOURS_AGO = 'SINCE_2_HOURS_AGO',
  SINCE_4_HOURS_AGO = 'SINCE_4_HOURS_AGO',
  SINCE_TODAY = 'SINCE_TODAY',
  SINCE_YESTERDAY = 'SINCE_YESTERDAY',
  SINCE_1_WEEK_AGO = 'SINCE_1_WEEK_AGO',
  SINCE_2_WEEKS_AGO = 'SINCE_2_WEEKS_AGO',
  SINCE_1_MONTH_AGO = 'SINCE_1_MONTH_AGO',
  SINCE_2_MONTHS_AGO = 'SINCE_2_MONTHS_AGO',
  SINCE_3_MONTHS_AGO = 'SINCE_3_MONTHS_AGO',
  SINCE_6_MONTHS_AGO = 'SINCE_6_MONTHS_AGO',
  SINCE_1_YEAR_AGO = 'SINCE_1_YEAR_AGO',
  SINCE_2_YEARS_AGO = 'SINCE_2_YEARS_AGO',
}

/** If you update this make sure to update the {@link sinceTimeFilterTypeValues} */
export type SinceTimeFilterType = 'updated' | 'visited';

/**
 * Holds values of {@link SinceTimeFilterType}
 * */
export const sinceTimeFilterTypeValues: SinceTimeFilterType[] = ['updated', 'visited'];
