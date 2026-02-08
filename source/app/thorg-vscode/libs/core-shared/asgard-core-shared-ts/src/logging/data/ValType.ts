import { UserSpecificity } from './UserSpecificity';

export class ValType {
  constructor(
    public name: string,
    public userSpecificity: UserSpecificity
  ) {
  }

  static FILE_PATH_STR_ARRAY: ValType = new ValType('FILE_PATH_STR_ARRAY', UserSpecificity.USER_SPECIFIC);

  static SERVER_STATE_MACHINE_STATE_STATUS: ValType = new ValType(
    'SERVER_STATE_MACHINE_STATE_STATUS',
    UserSpecificity.USER_AGNOSTIC
  );

  static DEV_FULL_CMD: ValType = new ValType('DEV_FULL_CMD', UserSpecificity.USER_SPECIFIC);

  static ISSUE_MESSAGE: ValType = new ValType('ISSUE_MESSAGE', UserSpecificity.USER_SPECIFIC);

  static LOG_ENTRY: ValType = new ValType('LOG_ENTRY', UserSpecificity.USER_SPECIFIC);
  static NOTE: ValType = new ValType('NOTE', UserSpecificity.USER_SPECIFIC);
  static NOTE_ID_WITH_PATH = new ValType('NOTE_ID_WITH_PATH', UserSpecificity.USER_SPECIFIC);

  static NOTE_NAME: ValType = new ValType('NOTE_NAME', UserSpecificity.USER_SPECIFIC);
  static VAULT_NAME: ValType = new ValType('VAULT_NAME', UserSpecificity.USER_SPECIFIC);
  static MACHINE_NAME: ValType = new ValType('MACHINE_NAME', UserSpecificity.USER_SPECIFIC);
  static THORG_USERNAME: ValType = new ValType('THORG_USERNAME', UserSpecificity.USER_SPECIFIC);

  static NOTE_ID: ValType = new ValType('NOTE_ID', UserSpecificity.USER_AGNOSTIC);
  static INITIAL_SETUP_DATA = new ValType('INITIAL_SETUP_DATA', UserSpecificity.USER_SPECIFIC);

  /** This is doc note from within [Thorg External Hierarchy](thorg://notes/fbwwxkfauliirpv2lngiztg)
   *  this is NOT to be used for regular NOTE_IDs that Thorg is processing.
   *
   *  Deprecated: Use DOC_NOTE_ID_V2 instead.
   *  */
  static DOC_NOTE_ID: ValType = new ValType('DOC_NOTE_ID', UserSpecificity.USER_AGNOSTIC);
  /**
   * [CLIENT_DOC_NOTE_ID](thorg://notes/duwv9ry0xf6o3muvqwr9d3i)
   *
   */
  static DOC_NOTE_ID_V2: ValType = new ValType('CLIENT_DOC_NOTE_ID', UserSpecificity.USER_AGNOSTIC);


  /**
   * Don't use this directly instead use the ValError(err) abstraction
   * to wrap your errors as values.
   * */
  static ERROR: ValType = new ValType('ERROR_TS', UserSpecificity.USER_SPECIFIC);

  static PATH_STR: ValType = new ValType('PATH_STR', UserSpecificity.USER_SPECIFIC);

  /** Info message can include user specific information such as what note they selected etc..  */
  static USER_INFO_MESSAGE: ValType = new ValType('INFO_MESSAGE', UserSpecificity.USER_SPECIFIC);
  static SEARCH_QUERY: ValType = new ValType('SEARCH_QUERY', UserSpecificity.USER_SPECIFIC);
  static OBJ_USER_SPECIFIC = new ValType('OBJ_USER_SPECIFIC', UserSpecificity.USER_SPECIFIC);
  static ARR_USER_SPECIFIC = new ValType('ARR_USER_SPECIFIC', UserSpecificity.USER_SPECIFIC);
  static COUNT = new ValType('COUNT', UserSpecificity.USER_NON_IDENTIFYING);
  static PORT = new ValType('PORT', UserSpecificity.USER_AGNOSTIC);
  static JAVA_VERSION = new ValType('JAVA_VERSION', UserSpecificity.USER_NON_IDENTIFYING);
  static SYSTEM_CHECK_ERROR_MESSAGE = new ValType(
    'SYSTEM_CHECK_ERROR_MESSAGE',
    UserSpecificity.USER_NON_IDENTIFYING
  );
  static JAVA_VERSION_CHECK_RESULT = new ValType(
    'JAVA_VERSION_CHECK_RESULT',
    UserSpecificity.USER_NON_IDENTIFYING
  );
  static JAVA_FIND_TYPE = new ValType('JAVA_FIND_TYPE', UserSpecificity.USER_NON_IDENTIFYING_METADATA);
  static EXIT_CODE: ValType = new ValType('EXIT_CODE', UserSpecificity.USER_AGNOSTIC);
  static PROCESS_SIGNAL: ValType = new ValType('PROCESS_SIGNAL', UserSpecificity.USER_AGNOSTIC);
  static PROCESS_ID: ValType = new ValType('PROCESS_ID', UserSpecificity.USER_AGNOSTIC);

  /**
   * STDOUT from thorg server could have user-specific values in its output. Hence, we must deem
   * it as user-specific. */
  static THORG_SERVER_STDOUT: ValType = new ValType('THORG_SERVER_STDOUT', UserSpecificity.USER_SPECIFIC);
  static THORG_SERVER_STDERR: ValType = new ValType('THORG_SERVER_STDERR', UserSpecificity.USER_SPECIFIC);

  /** For JVM arguments like -Xms, -Xmx etc. */
  static JVM_ARGUMENTS = new ValType('JVM_ARGUMENTS', UserSpecificity.USER_NON_IDENTIFYING);

  /** For the 'java' command or full path to java executable */
  static JAVA_COMMAND = new ValType('JAVA_COMMAND', UserSpecificity.USER_NON_IDENTIFYING);

  /** For memory values in MB */
  static MEMORY_MB = new ValType('MEMORY_MB', UserSpecificity.USER_NON_IDENTIFYING);

  /** For boolean values */
  static BOOLEAN = new ValType('BOOLEAN', UserSpecificity.USER_AGNOSTIC);

  /** For timeout values in milliseconds */
  static TIMEOUT_MS = new ValType('TIMEOUT_MS', UserSpecificity.USER_AGNOSTIC);

  static MILLIS_ELAPSED = new ValType('MILLIS_ELAPSED', UserSpecificity.USER_AGNOSTIC);

  static FILE = new ValType('FILE', UserSpecificity.USER_SPECIFIC);
  static FILE_PATH = new ValType('FILE_PATH', UserSpecificity.USER_SPECIFIC);

  static CURL_COMMAND = new ValType('CURL_COMMAND', UserSpecificity.USER_SPECIFIC);

  static THORG_SYSTEM_FILE_CONTENT: ValType = new ValType(
    'THORG_SYSTEM_FILE_CONTENT',
    UserSpecificity.USER_AGNOSTIC_UNLESS_MANUALLY_OVERWRITTEN
  );

  /** For VSCode command IDs like 'thorg.search.quick.in-subtree.all' */
  static COMMAND_ID = new ValType('COMMAND_ID', UserSpecificity.USER_AGNOSTIC);

  /** For JRE download URLs */
  static JRE_DOWNLOAD_URL = new ValType('JRE_DOWNLOAD_URL', UserSpecificity.USER_AGNOSTIC);

  /** For JRE download progress (bytes downloaded) */
  static JRE_DOWNLOAD_PROGRESS_BYTES = new ValType('JRE_DOWNLOAD_PROGRESS_BYTES', UserSpecificity.USER_AGNOSTIC);

  /** For download size in bytes */
  static DOWNLOAD_SIZE_BYTES = new ValType('DOWNLOAD_SIZE_BYTES', UserSpecificity.USER_AGNOSTIC);

  /** For platform information like linux/windows/mac */
  static PLATFORM_OS = new ValType('PLATFORM_OS', UserSpecificity.USER_AGNOSTIC);

  /** For architecture information like x64/aarch64 */
  static PLATFORM_ARCH = new ValType('PLATFORM_ARCH', UserSpecificity.USER_AGNOSTIC);

  /** For JRE version like '17' */
  static JRE_VERSION_REQUESTED = new ValType('JRE_VERSION_REQUESTED', UserSpecificity.USER_AGNOSTIC);

  /** For archive file paths during JRE extraction */
  static JRE_ARCHIVE_FILE_PATH = new ValType('JRE_ARCHIVE_FILE_PATH', UserSpecificity.USER_SPECIFIC);

  /** For JRE extraction directory paths */
  static JRE_EXTRACTION_DIR_PATH = new ValType('JRE_EXTRACTION_DIR_PATH', UserSpecificity.USER_SPECIFIC);

  static DATA_TO_STRINGIFY_TO_JSON = new ValType('DATA_TO_STRINGIFY_TO_JSON', UserSpecificity.USER_SPECIFIC);

  /** For EULA version strings (YYYY-MM-DD format) */
  static EULA_VERSION = new ValType('EULA_VERSION', UserSpecificity.USER_AGNOSTIC);

  /** For previously accepted EULA version */
  static EULA_VERSION_PREVIOUS = new ValType('EULA_VERSION_PREVIOUS', UserSpecificity.USER_AGNOSTIC);

  /** For EULA acceptance state information */
  static EULA_ACCEPTANCE_STATE = new ValType('EULA_ACCEPTANCE_STATE', UserSpecificity.USER_AGNOSTIC);

  /** For user decisions (accept/reject) */
  static USER_DECISION = new ValType('USER_DECISION', UserSpecificity.USER_AGNOSTIC);

  /** For directory monitoring health check type identifier */
  static DIR_MONITORING_HEALTH_TYPE = new ValType('DIR_MONITORING_HEALTH_TYPE', UserSpecificity.USER_AGNOSTIC);

  /** For directory monitoring health check pass/fail results */
  static DIR_MONITORING_HEALTH_PASSED = new ValType('DIR_MONITORING_HEALTH_PASSED', UserSpecificity.USER_AGNOSTIC);

  /** For directory monitoring health check messages (may contain user-specific information like paths) */
  static DIR_MONITORING_HEALTH_MESSAGE = new ValType('DIR_MONITORING_HEALTH_MESSAGE', UserSpecificity.USER_SPECIFIC);

  /** For milliseconds since epoch (UTC) timestamps */
  static EPOCH_MILLIS = new ValType('EPOCH_MILLIS', UserSpecificity.USER_AGNOSTIC);

  /** For log file base names (e.g., 'app', 'server') */
  static LOG_FILE_BASE_NAME = new ValType('LOG_FILE_BASE_NAME', UserSpecificity.USER_AGNOSTIC);

  /** For date strings in YYYY_MM_DD format */
  static DATE_STRING_YYYY_MM_DD = new ValType('DATE_STRING_YYYY_MM_DD', UserSpecificity.USER_AGNOSTIC);

  /** For log entry counts */
  static LOG_ENTRY_COUNT = new ValType('LOG_ENTRY_COUNT', UserSpecificity.USER_NON_IDENTIFYING);

  /** For line numbers in files */
  static LINE_NUMBER = new ValType('LINE_NUMBER', UserSpecificity.USER_AGNOSTIC);

  /** For SSE connection URLs (includes server address) */
  static SSE_URL = new ValType('SSE_URL', UserSpecificity.USER_SPECIFIC);

  /** For SSE EventSource readyState (0=CONNECTING, 1=OPEN, 2=CLOSED) */
  static SSE_READY_STATE = new ValType('SSE_READY_STATE', UserSpecificity.USER_AGNOSTIC);

  /** For SSE event data payload (may contain user-specific content) */
  static SSE_EVENT_DATA = new ValType('SSE_EVENT_DATA', UserSpecificity.USER_SPECIFIC);

  /** For SSE event type name */
  static SSE_EVENT_TYPE = new ValType('SSE_EVENT_TYPE', UserSpecificity.USER_AGNOSTIC);


  /** For retry attempt number (1-based: attempt 1, 2, 3...) */
  static RETRY_ATTEMPT = new ValType('RETRY_ATTEMPT', UserSpecificity.USER_AGNOSTIC);

  /** For maximum retry attempts configured */
  static RETRY_MAX_ATTEMPTS = new ValType('RETRY_MAX_ATTEMPTS', UserSpecificity.USER_AGNOSTIC);

  /** For delay in milliseconds before next retry */
  static RETRY_DELAY_MS = new ValType('RETRY_DELAY_MS', UserSpecificity.USER_AGNOSTIC);

  /** For operation name being retried */
  static RETRY_OPERATION_NAME = new ValType('RETRY_OPERATION_NAME', UserSpecificity.USER_AGNOSTIC);

  /** For the resolved VSCode theme data (color values extracted from CSS variables) */
  static RESOLVED_VSCODE_THEME = new ValType('RESOLVED_VSCODE_THEME', UserSpecificity.USER_NON_IDENTIFYING);
}
