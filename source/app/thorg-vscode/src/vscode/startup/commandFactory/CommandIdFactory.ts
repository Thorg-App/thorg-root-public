import {
  SinceTimeFilter,
  PredefinedTimeFilterStringUtil,
  SinceTimeFilterType,
  verifySimple,
  SearchNotesRequestOptionalFields,
  sinceTimeFilterTypeValues,
} from '@thorg/core-shared';

export class SinceTimeFilterCommandData {
  constructor(
    public readonly commandId: string,
    public readonly sinceTimeFilter: SinceTimeFilter,
    public readonly sinceTimeFilterType: SinceTimeFilterType,
    /**
     * Examples:
     * - "updated since yesterday"
     * - "visited since 1 month ago"
     *   */
    public readonly displaySuffix: string,
    /**
     *  // Example-1:
     *  updateDateFilter: {
     *    predefined: this.sinceTimeFilter
     *  }
     *
     *  // Example-2:
     *  visitedDateFilter: {
     *    predefined: this.sinceTimeFilter
     *  }
     * */
    public readonly dateFilter: SearchNotesRequestOptionalFields
  ) {}
}

export class CommandIdFactory {
  constructor(private readonly predefinedTimeFilterStringUtil: PredefinedTimeFilterStringUtil) {}

  /**
   * Covers the following command IDs (added here for searchability):
   *
   * ### Updated since
   * - thorg.search.quick.updated-since.1-hour-ago
   * - thorg.search.quick.updated-since.2-hours-ago
   * - thorg.search.quick.updated-since.4-hours-ago
   * - thorg.search.quick.updated-since.today
   * - thorg.search.quick.updated-since.yesterday
   * - thorg.search.quick.updated-since.1-week-ago
   * - thorg.search.quick.updated-since.2-weeks-ago
   * - thorg.search.quick.updated-since.1-month-ago
   * - thorg.search.quick.updated-since.2-months-ago
   * - thorg.search.quick.updated-since.3-months-ago
   * - thorg.search.quick.updated-since.6-months-ago
   * - thorg.search.quick.updated-since.1-year-ago
   * - thorg.search.quick.updated-since.2-years-ago
   *
   * ### Visited since
   * - thorg.search.quick.visited-since.1-hour-ago
   * - thorg.search.quick.visited-since.2-hours-ago
   * - thorg.search.quick.visited-since.4-hours-ago
   * - thorg.search.quick.visited-since.today
   * - thorg.search.quick.visited-since.yesterday
   * - thorg.search.quick.visited-since.1-week-ago
   * - thorg.search.quick.visited-since.2-weeks-ago
   * - thorg.search.quick.visited-since.1-month-ago
   * - thorg.search.quick.visited-since.2-months-ago
   * - thorg.search.quick.visited-since.3-months-ago
   * - thorg.search.quick.visited-since.6-months-ago
   * - thorg.search.quick.visited-since.1-year-ago
   * - thorg.search.quick.visited-since.2-years-ago
   * */
  public quickSearchSinceFiltered(): SinceTimeFilterCommandData[] {
    return sinceTimeFilterTypeValues
      .map((filterType) => {
        return this.permuteForSinceFilter(`thorg.search.quick`, filterType);
      })
      .flat();
  }

  /**
   * Covers the following command IDs (added here for searchability):
   *
   * ### Updated since
   * - thorg.search.quick.in-subtree.updated-since.1-hour-ago
   * - thorg.search.quick.in-subtree.updated-since.2-hours-ago
   * - thorg.search.quick.in-subtree.updated-since.4-hours-ago
   * - thorg.search.quick.in-subtree.updated-since.today
   * - thorg.search.quick.in-subtree.updated-since.yesterday
   * - thorg.search.quick.in-subtree.updated-since.1-week-ago
   * - thorg.search.quick.in-subtree.updated-since.2-weeks-ago
   * - thorg.search.quick.in-subtree.updated-since.1-month-ago
   * - thorg.search.quick.in-subtree.updated-since.2-months-ago
   * - thorg.search.quick.in-subtree.updated-since.3-months-ago
   * - thorg.search.quick.in-subtree.updated-since.6-months-ago
   * - thorg.search.quick.in-subtree.updated-since.1-year-ago
   * - thorg.search.quick.in-subtree.updated-since.2-years-ago
   *
   * ### Visited since
   * - thorg.search.quick.in-subtree.visited-since.1-hour-ago
   * - thorg.search.quick.in-subtree.visited-since.2-hours-ago
   * - thorg.search.quick.in-subtree.visited-since.4-hours-ago
   * - thorg.search.quick.in-subtree.visited-since.today
   * - thorg.search.quick.in-subtree.visited-since.yesterday
   * - thorg.search.quick.in-subtree.visited-since.1-week-ago
   * - thorg.search.quick.in-subtree.visited-since.2-weeks-ago
   * - thorg.search.quick.in-subtree.visited-since.1-month-ago
   * - thorg.search.quick.in-subtree.visited-since.2-months-ago
   * - thorg.search.quick.in-subtree.visited-since.3-months-ago
   * - thorg.search.quick.in-subtree.visited-since.6-months-ago
   * - thorg.search.quick.in-subtree.visited-since.1-year-ago
   * - thorg.search.quick.in-subtree.visited-since.2-years-ago
   * */
  public quickSearchInSubtreeSinceFiltered(): SinceTimeFilterCommandData[] {
    return sinceTimeFilterTypeValues
      .map((filterType) => {
        return this.permuteForSinceFilter(`thorg.search.quick.in-subtree`, filterType);
      })
      .flat();
  }

  private permuteForSinceFilter(prefix: string, filterType: SinceTimeFilterType) {
    verifySimple(!prefix.endsWith('.'), 'Prefix should not end with a dot.');

    const allFilters = Object.values(SinceTimeFilter);

    return allFilters.map((filter) => {
      const commandSuffix = this.predefinedTimeFilterStringUtil.getCommandSuffix(filter);

      const displaySuffix = this.predefinedTimeFilterStringUtil.getSinceDisplayNameSuffix(filter, filterType);

      return new SinceTimeFilterCommandData(
        `${prefix}.${filterType}-since.${commandSuffix}`,
        filter,
        filterType,
        displaySuffix,
        this.getSinceDateFilterForSearchRequest(filter, filterType)
      );
    });
  }

  private getSinceDateFilterForSearchRequest(
    filter: SinceTimeFilter,
    filterType: SinceTimeFilterType
  ): SearchNotesRequestOptionalFields {
    if (filterType === 'updated') {
      return { updateDateFilter: { predefined: filter } };
    } else if (filterType === 'visited') {
      return { visitedDateFilter: { predefined: filter } };
    } else {
      throw new Error(`Unknown filter type: ${filterType}`);
    }
  }
}
