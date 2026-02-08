import { IDirectory } from '../../Directory';

/**
 * [$HOME/.thorg/not-under-scm/generated-reports/error-reports](https://notes.thorg.app/notes/2z0ehqd8tipw7fjtfaiv2pv)
 *
 * Lives under {@link GeneratedReportsDirectory}
 *
 * @AnchorPoint("anchor_point.5QwulV0mSsAt8RHFs9CwcxAq.E")
 */
export interface ErrorReportsDirectory extends IDirectory {
  readonly __brand: typeof ErrorReportsDirectory.BRAND;
}

export namespace ErrorReportsDirectory {
  export const NAME: string = 'error-reports';
  export const BRAND = 'ErrorReportsDirectory' as const;
}
