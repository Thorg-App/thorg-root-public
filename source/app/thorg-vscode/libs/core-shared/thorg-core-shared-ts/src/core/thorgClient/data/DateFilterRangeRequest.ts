/**
 * Represents a custom date range filter for searches.
 * Both dates are optional and should be provided as ISO 8601 strings.
 */
export interface DateFilterRangeRequest {
  /** Start date (inclusive). ISO 8601 string format. */
  fromInclusive?: string;

  /** End date (inclusive). ISO 8601 string format. */
  toInclusive?: string;
}
