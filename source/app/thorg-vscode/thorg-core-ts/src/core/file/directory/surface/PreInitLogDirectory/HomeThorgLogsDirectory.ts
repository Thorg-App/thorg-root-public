import { IDirectory } from '../../Directory';

/**
 * [$HOME/.thorg/not-under-scm/logs](thorg://notes/02wql5oic78pqjncehu9ow2)
 *
 *  @AnchorPoint("anchor_point.n2Ads52Z6SJzR5OSHd9Mw90v.E")
 * */
export interface HomeThorgLogsDirectory extends IDirectory {
  readonly __brand: typeof HomeThorgLogsDirectory.BRAND;
}

export namespace HomeThorgLogsDirectory {
  export const BRAND = 'HomeThorgLogsDirectory' as const;
}
