import { IDirectory } from '../../Directory';

/**
 * $HOME/.thorg/not-under-scm/user-messages
 *
 * Directory for user-facing message files (reports, notifications, etc.).
 * Lives under {@link NotUnderSCMHomeDirectory}
 *
 * Currently used by:
 * - CaptureLogsCommand: Stores captured logs reports for user submission
 */
export interface UserMessagesDirectory extends IDirectory {
  readonly __brand: typeof UserMessagesDirectory.BRAND;
}

export namespace UserMessagesDirectory {
  export const NAME: string = 'user-messages';
  export const BRAND = 'UserMessagesDirectory' as const;
}
