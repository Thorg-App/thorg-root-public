import { SinceTimeFilter, SinceTimeFilterType } from './SinceTimeFilter';

export class PredefinedTimeFilterStringUtil {
  getCommandSuffix(filter: SinceTimeFilter) {
    switch (filter) {
      case SinceTimeFilter.SINCE_1_HOUR_AGO:
        return `1-hour-ago`;
      case SinceTimeFilter.SINCE_2_HOURS_AGO:
        return `2-hours-ago`;
      case SinceTimeFilter.SINCE_4_HOURS_AGO:
        return `4-hours-ago`;
      case SinceTimeFilter.SINCE_TODAY:
        return `today`;
      case SinceTimeFilter.SINCE_YESTERDAY:
        return `yesterday`;
      case SinceTimeFilter.SINCE_1_WEEK_AGO:
        return `1-week-ago`;
      case SinceTimeFilter.SINCE_2_WEEKS_AGO:
        return `2-weeks-ago`;
      case SinceTimeFilter.SINCE_1_MONTH_AGO:
        return `1-month-ago`;
      case SinceTimeFilter.SINCE_2_MONTHS_AGO:
        return `2-months-ago`;
      case SinceTimeFilter.SINCE_3_MONTHS_AGO:
        return `3-months-ago`;
      case SinceTimeFilter.SINCE_6_MONTHS_AGO:
        return `6-months-ago`;
      case SinceTimeFilter.SINCE_1_YEAR_AGO:
        return `1-year-ago`;
      case SinceTimeFilter.SINCE_2_YEARS_AGO:
        return `2-years-ago`;
      default:
        return `unknown time filter`;
    }
  }

  getSinceDisplayNameSuffix(filter: SinceTimeFilter, filterType: SinceTimeFilterType): string {
    switch (filter) {
      case SinceTimeFilter.SINCE_1_HOUR_AGO:
        return `${filterType} since 1 hour ago`;
      case SinceTimeFilter.SINCE_2_HOURS_AGO:
        return `${filterType} since 2 hours ago`;
      case SinceTimeFilter.SINCE_4_HOURS_AGO:
        return `${filterType} since 4 hours ago`;
      case SinceTimeFilter.SINCE_TODAY:
        return `${filterType} since today`;
      case SinceTimeFilter.SINCE_YESTERDAY:
        return `${filterType} since yesterday`;
      case SinceTimeFilter.SINCE_1_WEEK_AGO:
        return `${filterType} since 1 week ago`;
      case SinceTimeFilter.SINCE_2_WEEKS_AGO:
        return `${filterType} since 2 weeks ago`;
      case SinceTimeFilter.SINCE_1_MONTH_AGO:
        return `${filterType} since 1 month ago`;
      case SinceTimeFilter.SINCE_2_MONTHS_AGO:
        return `${filterType} since 2 months ago`;
      case SinceTimeFilter.SINCE_3_MONTHS_AGO:
        return `${filterType} since 3 months ago`;
      case SinceTimeFilter.SINCE_6_MONTHS_AGO:
        return `${filterType} since 6 months ago`;
      case SinceTimeFilter.SINCE_1_YEAR_AGO:
        return `${filterType} since 1 year ago`;
      case SinceTimeFilter.SINCE_2_YEARS_AGO:
        return `${filterType} since 2 years ago`;
      default:
        return `${filterType} with unknown time filter`;
    }
  }
}
