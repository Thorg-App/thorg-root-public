/**
 * A collection of constant error messages specific to the {@link ThorgServerStarter} class.
 * These messages are intended to be used as the `message` property in `ThorgServerStarterError` instances.
 * They should not contain dynamic values; dynamic values should be passed via the `values` array
 * in `ThorgErrorOptions`.
 */
export const ThorgServerStarterErrorMessages = {
  /** Error message for when the mandatory `jarPath` option is missing. */
  MISSING_JAR_PATH: 'Mandatory option "jarPath" is missing for ThorgServerStarter.',
  JAR_EXISTS_BUT_IS_NOT_A_FILE: 'JAR path exists but is not a file.',
  /** Error message for when the mandatory `workspacePath` option is missing. */
  MISSING_WORKSPACE_PATH: 'Mandatory option "workspacePath" is missing for ThorgServerStarter.',
  /** Error message for when the Thorg server JAR file cannot be found or accessed. */
  JAR_ACCESS_FAILED: 'Thorg server JAR not found or not accessible at the specified path.',
  /** Error message for when the workspace path is not a directory or cannot be accessed. */
  WORKSPACE_PATH_ACCESS_FAILED: 'Workspace path not found or not accessible at the specified path.',
  /** Error message for when the workspace path exists but is not a directory. */
  WORKSPACE_PATH_NOT_DIRECTORY: 'Workspace path exists but is not a directory.',
  /** Error message for when the `cp.spawn` call fails immediately. */
  SPAWN_FAILED_IMMEDIATE:
    'Failed to spawn Thorg server process. The spawn operation failed immediately, possibly due to invalid Java executable path or insufficient permissions.',
  /** Error message for an unexpected null `ChildProcess` instance after a non-throwing spawn call. */
  CHILD_PROCESS_NULL_AFTER_SPAWN:
    'Internal error: ChildProcess instance is null after spawn call, which should not happen if spawn did not throw.',
  /** Error message for when the child process emits an 'error' event. */
  PROCESS_EMITTED_ERROR:
    'Thorg server process failed to start or was unexpectedly terminated. The process emitted an "error" event.',
  /** Error message for when an error occurs while trying to stop the server process. */
  STOP_PROCESS_ERROR: 'Failed to stop Thorg server process. An error occurred during the stop operation.',
  /** Error message for when attempting to start a server that is already running. */
  ALREADY_RUNNING: 'Cannot start Thorg server: a server process is already running or in the process of starting.',
} as const;
