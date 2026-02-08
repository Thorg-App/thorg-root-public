/**
 * A collection of constant error messages specific to process management.
 */
export const ProcessErrorMessages = {
  PROCESS_SPAWN_FAILED: 'Failed to spawn the process. The operation failed immediately.',
  PROCESS_STOP_FAILED: 'Failed to stop the process. An error occurred during the stop operation.',
  PROCESS_STOP_REQUEST_FAILED: 'Failed to send stop request (SIGTERM) to the process.',
  PROCESS_ALREADY_STOPPED_OR_NOT_RUNNING:
    'Process cannot be stopped because it is not running or already stopped.',
  FORCE_KILL_FAILED: 'Failed to force-kill the process after graceful termination timeout.',
} as const;
