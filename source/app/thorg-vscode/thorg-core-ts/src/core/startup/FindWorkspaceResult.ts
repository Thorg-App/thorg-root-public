import { DirectoryWorkspace } from '../file/directory/specific/DirectoryWorkspace';

/**
 * A discriminated union representing the result of a workspace search operation.
 * It can either be a {@link FindWorkspaceResult} or a {@link WorkspaceNotFoundResult}.
 */
export type FindWorkspaceResult = WorkspaceFoundResult | WorkspaceNotFoundResult;

/**
 * Represents the result of an unsuccessful workspace search, indicating that no workspace was found.
 */
export type WorkspaceNotFoundResult = {
  /** Indicates that a workspace directory was not found. */
  isFound: false;

  /** A blurb of information about how the workspace search concluded. */
  blurb: string;

  /** The start directory that was checked. */
  startPath: string;
};

/**
 * Represents the result of a successful workspace search, indicating that a workspace was found.
 * The `path` property contains the absolute path to the workspace directory.
 */
export type WorkspaceFoundResult = {
  /** Indicates whether a workspace directory was found. */
  isFound: true;

  workspaceDirectory: DirectoryWorkspace;

  /** A blurb of information about how the workspace was found. */
  blurb: string;

  /** The start directory that was checked. */
  startPath: string;
};
