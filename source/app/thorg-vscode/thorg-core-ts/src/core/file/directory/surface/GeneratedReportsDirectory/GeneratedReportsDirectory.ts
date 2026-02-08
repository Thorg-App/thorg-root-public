import { IDirectory } from '../../Directory';
import { ErrorReportsDirectory } from './ErrorReportsDirectory';

/**
 * [$HOME/.thorg/not-under-scm/generated-reports](https://notes.thorg.app/notes/6qn8duheucbuodern5dh3rx)
 *
 * Lives under {@link NotUnderSCMHomeDirectory}
 *
 * @AnchorPoint("anchor_point.tifVEazcu6qimZ68AqhPzDeM.E")
 */
export interface GeneratedReportsDirectory extends IDirectory {
  readonly __brand: typeof GeneratedReportsDirectory.BRAND;
  readonly errorReports: ErrorReportsDirectory;
}

export namespace GeneratedReportsDirectory {
  export const NAME: string = 'generated-reports';
  export const BRAND = 'GeneratedReportsDirectory' as const;
}
