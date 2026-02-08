/**
 * Response from directory monitoring health check endpoint.
 *
 * Contains both machine-readable status and human-readable message
 * formatted in markdown for direct display to users.
 */
export interface DirectoryMonitoringHealthResponse {
  /**
   * Whether the directory monitoring health check passed.
   * - true: Monitoring is functioning correctly, no action needed
   * - false: Monitoring has issues, user should see message
   */
  passed: boolean;

  /**
   * User-facing message in Markdown format, ready for display.
   *
   * Message content varies by operating system and health check result:
   * - Linux: Includes inotify limit info and link to increase limit docs
   * - Other OS: Generic failure message and link to file issue
   * - Always includes appropriate emoji (✅ or ⚠️)
   */
  message: string;
}
