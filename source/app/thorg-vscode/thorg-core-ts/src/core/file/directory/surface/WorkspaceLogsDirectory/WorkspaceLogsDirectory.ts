import { IDirectory } from '../../Directory';

/**
 * [$WORKSPACE_DIR/.thorg/tmp/logs](thorg://notes/tdmvkl8kc4l9x67wmnb1gde)
 *
 * @AnchorPoint("anchor_point.oUtVnckf7etJzUw6lUPvNib4.E") */
export interface WorkspaceLogsDirectory extends IDirectory {
  readonly __brand: typeof WorkspaceLogsDirectory.BRAND;
}

export namespace WorkspaceLogsDirectory {
  export const BRAND = 'WorkspaceLogsDirectory' as const;
}
