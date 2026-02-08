import { DateFilterRequest } from './DateFilterRequest';

/** This search request maps to
 * [SearchRequest](thorg://notes/lyuooprjie8i95ru4rocz4g) in the thorg server API. */
export interface SearchNotesRequest {
  searchString: string;
  maxResultCount?: number;

  /** Date filter for limiting search results by update time. */
  updateDateFilter?: DateFilterRequest;

  visitedDateFilter?: DateFilterRequest;

  noteNameTruncationMaxLength: number;
  /**
   * Here to power hierarchy filtering in searches.
   *
   * [CommonRetrieveRequest.inSubtreeNameFilter](thorg://notes/seugcbwy1w89rxypnnhmblg)
   *  */
  inSubtreeNameFilter?: string;
}

/** Optional fields from SearchNotesRequest that can be provided as additional search parameters. */
export type SearchNotesRequestOptionalFields = Partial<
  Pick<SearchNotesRequest, 'maxResultCount' | 'updateDateFilter' | 'visitedDateFilter'>
>;
