import { IDirectory } from '../../Directory';

/**
 * [$HOME/.thorg/not-under-scm/combined-logs](thorg://notes/ar9j5kruvnzbtkzv82hpehy)
 *
 * Lives under {@link NotUnderSCMHomeDirectory}
 *
 * @AnchorPoint("anchor_point.L2JPDGN3ALmwLhF1mCLbkcFD.E")
 */
export interface CombinedLogsDirectory extends IDirectory {
  readonly __brand: typeof CombinedLogsDirectory.BRAND;
}

export namespace CombinedLogsDirectory {
  export const NAME: string = 'combined-logs';
  export const BRAND = 'CombinedLogsDirectory' as const;
}
