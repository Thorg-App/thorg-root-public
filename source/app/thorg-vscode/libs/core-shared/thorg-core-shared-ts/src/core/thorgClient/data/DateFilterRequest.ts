import { SinceTimeFilter } from './predefinedTimeFilter/SinceTimeFilter';
import { DateFilterRangeRequest } from './DateFilterRangeRequest';

/**
 * Date filter for searches, supporting both predefined time filters and custom date ranges.
 * Only one of the filter types should be specified.
 */
export interface DateFilterRequest {
  /** Use a predefined time filter (e.g., SINCE_TODAY, SINCE_1_HOUR_AGO) */
  predefined?: SinceTimeFilter;

  /** Use a custom date range */
  customRange?: DateFilterRangeRequest;
}
