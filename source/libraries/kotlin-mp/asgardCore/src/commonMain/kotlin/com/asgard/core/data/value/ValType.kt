package com.asgard.core.data.value

import com.asgard.core.file.Directory
import com.asgard.core.file.File
import com.asgard.core.file.FilePath
import com.asgard.core.out.LogLevel
import com.asgard.core.out.data.OutDataLine
import com.asgard.core.thorgSpecific.data.ThorgDocNoteId
import com.asgard.core.util.dev.CurlCommand
import kotlin.reflect.KClass
import kotlin.time.Duration

/**
 * Type of value.
 *
 *  Motivation use case is it so be able to assign values to types that are being logged.
 *
 *  @param userSpecificity Whether the value is user specific or not.
 *  @param expectedValClass The expected class of the value when used with [[Val]]]
 *
 * This class also needs to match source/app/thorg-vscode/src/logging/data/ValType.ts
 * If you make updates to this class, instead of manually updating the Typescript class,
 * please consider implementing automation via:
 * [Sync Enum from Kotlin](thorg://notes/ggtbi59j7jlggyndkm6j6ol)
 *
 */
enum class ValType(
  val userSpecificity: UserSpecificity,
  val expectedValClass: KClass<*>,
) {
  DIRECTORY(UserSpecificity.USER_SPECIFIC, Directory::class),
  FILE_NAME(UserSpecificity.USER_SPECIFIC, String::class),
  FILE_PATH_STRING(UserSpecificity.USER_SPECIFIC, String::class),
  FILE_PATH_TYPED(UserSpecificity.USER_SPECIFIC, FilePath::class),
  FILE_PATHS_AS_STRING_LIST(UserSpecificity.USER_SPECIFIC, List::class),
  FILE_EXTENSION(UserSpecificity.USER_SPECIFIC, String::class),
  FILE(UserSpecificity.USER_SPECIFIC, File::class),
  PID_FILE_CONTENT(UserSpecificity.USER_AGNOSTIC_UNLESS_MANUALLY_OVERWRITTEN, String::class),
  FILE_CONTENT(UserSpecificity.USER_SPECIFIC, String::class),
  FILE_NAME_USER_AGNOSTIC(UserSpecificity.USER_AGNOSTIC, String::class),
  FILE_PATH_USER_AGNOSTIC(UserSpecificity.USER_AGNOSTIC, String::class),
  GIT_REPO_URL(UserSpecificity.USER_SPECIFIC, String::class),
  GIT_IGNORE_ENTRY_SYSTEM_CREATED(UserSpecificity.USER_AGNOSTIC, String::class),
  GIT_COMMIT_MSG(UserSpecificity.USER_SPECIFIC, String::class),
  GIT_BRANCH_NAME(UserSpecificity.USER_SPECIFIC, String::class),

  /**
   * We will be treating YAML path as user agnostic as long as we aren't using
   * users to define their own user specific paths in YAML
   *
   * ```
   * file:
   *    a: "A"
   *    b: "B"
   * ```
   *
   * Example of path in yaml is `[file, a]`
   * */
  PATH_IN_YAML(UserSpecificity.USER_AGNOSTIC, List::class),

  /**
   * String type is useful when we are reading port values from env variables
   * we don't know if it can be parsed to an integer yet.*/
  PORT_AS_STRING(UserSpecificity.USER_AGNOSTIC, String::class),
  PORT_AS_INT(UserSpecificity.USER_AGNOSTIC, Int::class),
  PORT_AS_LONG(UserSpecificity.USER_AGNOSTIC, Long::class),

  /** Note id of the user. */
  THORG_USER_NOTE_ID(UserSpecificity.USER_AGNOSTIC_UNLESS_MANUALLY_OVERWRITTEN, String::class),
  THORG_USER_NOTE_IDS(UserSpecificity.USER_AGNOSTIC_UNLESS_MANUALLY_OVERWRITTEN, List::class),

  /**
   * [SERVER_DOC_NOTE_ID (ValType)](thorg://notes/2eezkrybzpjize3tij0uf5s)
   *
   * Special val type as it represents externally facing documentation note id.
   *
   * @AnchorPoint("anchor_point.BvVVJMdk9W2CEVitEitRxehP.E")
   * */
  SERVER_DOC_NOTE_ID(UserSpecificity.USER_AGNOSTIC, ThorgDocNoteId::class),

  /** This could be the GIT commit hash, or it could be something like
   * HEAD being passed into as current commit identifier. */
  GIT_REV_STRING(UserSpecificity.USER_SPECIFIC_GUID_LIKE, String::class),
  GIT_COMMIT_HASH(UserSpecificity.USER_SPECIFIC_GUID_LIKE, String::class),
  SHELL_COMMAND(UserSpecificity.USER_SPECIFIC, String::class),
  SIZE(UserSpecificity.USER_AGNOSTIC, Any::class),
  VAULT_NAME(UserSpecificity.USER_SPECIFIC, String::class),
  LIST_OF_VAULT_NAMES(UserSpecificity.USER_SPECIFIC, List::class),
  LIST_OF_NOTE_NAMES_WITH_SEARCH_SCORE(UserSpecificity.USER_SPECIFIC, List::class),
  LIST_OF_NOTE_NAMES(UserSpecificity.USER_SPECIFIC, List::class),
  VAULT_PATHS(UserSpecificity.USER_SPECIFIC, List::class),

  /**
   * String representation (i.e. toString() method) of an actual Event object instance
   */
  EVENT_AS_STRING(UserSpecificity.USER_SPECIFIC, String::class),
  EVENT(UserSpecificity.USER_SPECIFIC, Any::class),
  FILE_HASH_WITH_PRESENCE(UserSpecificity.USER_AGNOSTIC, Any::class),

  /**
   * Event object serialized as a json string
   */
  SERIALIZED_EVENT(UserSpecificity.USER_SPECIFIC, String::class),
  EVENT_TYPE(UserSpecificity.USER_AGNOSTIC, Any::class),
  EVENT_SOURCE_COMPONENT_NAME(UserSpecificity.USER_AGNOSTIC, String::class),

  WORKSPACE_STATE(UserSpecificity.USER_AGNOSTIC, String::class),

  /**
   * [THROWABLE_KT](thorg://notes/jmiobqvqgc5w6hvnlxkem05)
   *
   * Throwable the parent class of exceptions and at times is used by standard interfaces.
   *
   * Exceptions can carry very use specific data within them so if we are storing exception
   * as one of the values we will set it as user specific.
   *
   * @AnchorPoint("anchor_point.QaRfAMIoPDCnpUh1sPqBiZLS.E")
   * */
  THROWABLE_KT(UserSpecificity.USER_SPECIFIC, Throwable::class),

  CLASS(UserSpecificity.USER_AGNOSTIC, KClass::class),

  COUNT(UserSpecificity.USER_NON_IDENTIFYING, Int::class),
  PID_PROCESS_ID(UserSpecificity.USER_AGNOSTIC, Long::class),

  METRIC_MILLIS(UserSpecificity.USER_AGNOSTIC, Long::class),
  SEARCH_HITS_COUNT(UserSpecificity.USER_AGNOSTIC, Long::class),
  MATCH_TYPE(UserSpecificity.USER_AGNOSTIC, Enum::class),
  NON_ZERO_SCORED_SEARCH_HIT_COUNT(UserSpecificity.USER_AGNOSTIC, Long::class),
  NUMBER_OF_NOTES(UserSpecificity.USER_NON_IDENTIFYING_METADATA, Int::class),
  NUMBER_OF_FILES(UserSpecificity.USER_NON_IDENTIFYING_METADATA, Int::class),
  NUMBER_OF_VAULTS(UserSpecificity.USER_NON_IDENTIFYING_METADATA, Int::class),
  NUMBER_OF_DOCUMENTS(UserSpecificity.USER_NON_IDENTIFYING_METADATA, Int::class),
  SEARCH_QUERY(UserSpecificity.USER_SPECIFIC, String::class),
  INNER_SEARCH_QUERY(UserSpecificity.USER_SPECIFIC, Any::class),
  GIT_SEGMENT_MARKER_TYPE(UserSpecificity.USER_AGNOSTIC, String::class),
  GIT_LINE_CONTEXT_WHAT_QUERY(UserSpecificity.USER_AGNOSTIC, String::class),

  /** Result of a deep health check operation */
  HEALTH_CHECK_RESULT(UserSpecificity.USER_AGNOSTIC, Any::class),

  /** Duration of a health check operation in milliseconds */
  HEALTH_CHECK_DURATION_MS(UserSpecificity.USER_AGNOSTIC, Long::class),

  NOTE_FRONT_MATTER_KEY(UserSpecificity.USER_AGNOSTIC_UNLESS_MANUALLY_OVERWRITTEN, String::class),
  NOTE_FRONT_MATTER_YAML_STRING(UserSpecificity.USER_SPECIFIC, String::class),
  NOTE_FRONT_MATTER_RAW(UserSpecificity.USER_SPECIFIC, String::class),
  NOTE_NAME(UserSpecificity.USER_SPECIFIC, String::class),
  NOTE_NAME_LOWERCASE(UserSpecificity.USER_SPECIFIC, String::class),
  NOTE_NAME_ORIGINAL_CASE(UserSpecificity.USER_SPECIFIC, String::class),
  NOTE(UserSpecificity.USER_SPECIFIC, Any::class),
  NOTE_ID(UserSpecificity.USER_AGNOSTIC_UNLESS_MANUALLY_OVERWRITTEN, String::class),
  MILLIS_STAMP(UserSpecificity.USER_AGNOSTIC, Long::class),
  MILLIS_DELAY(UserSpecificity.USER_AGNOSTIC, Long::class),
  NOTE_CONTENT_RAW(UserSpecificity.USER_SPECIFIC, String::class),

  SERVER_URL_USER_AGNOSTIC(UserSpecificity.USER_AGNOSTIC, String::class),
  SERVER_VERSION(UserSpecificity.USER_AGNOSTIC, String::class),
  JSON_SERVER_REQUEST(UserSpecificity.USER_SPECIFIC, String::class),
  OBJ_SERVER_REQUEST(UserSpecificity.USER_SPECIFIC, Any::class),
  JSON_USER_SPECIFIC(UserSpecificity.USER_SPECIFIC, String::class),

  GIT_GLOBAL_CONFIG_KEY(UserSpecificity.USER_AGNOSTIC, String::class),
  GIT_GLOBAL_CONFIG_VALUE(UserSpecificity.USER_SPECIFIC, String::class),

  /** This is a bit of lazy value, and should not be used for important data. */
  STRING_USER_AGNOSTIC(UserSpecificity.USER_AGNOSTIC, String::class),

  OBJ_USER_SPECIFIC(UserSpecificity.USER_SPECIFIC, Any::class),
  VISIT_ACTION(UserSpecificity.USER_AGNOSTIC, Any::class),

  /** Will contain note ID which can be user overwritten. */
  PENDING_VISIT_EVENT(UserSpecificity.USER_AGNOSTIC_UNLESS_MANUALLY_OVERWRITTEN, Any::class),
  VISIT_EVENT_COMPACTED(UserSpecificity.USER_AGNOSTIC, String::class),
  VISIT_PAIR_COMPACTED(UserSpecificity.USER_AGNOSTIC, String::class),
  SERVER_RESPONSE_BODY(UserSpecificity.USER_SPECIFIC, String::class),
  SUB_QUERY(UserSpecificity.USER_SPECIFIC, String::class),
  QUERY(UserSpecificity.USER_SPECIFIC, String::class),
  SEARCH_REQUEST_AS_JSON(UserSpecificity.USER_SPECIFIC, String::class),
  LIST_OF_FILES(UserSpecificity.USER_SPECIFIC, Any::class),
  FLAG_NAME(UserSpecificity.USER_AGNOSTIC, String::class),
  FLAG_NAMES(UserSpecificity.USER_AGNOSTIC, List::class),
  FLAG_STATE(UserSpecificity.USER_AGNOSTIC, Any::class),
  BOOLEAN(UserSpecificity.USER_AGNOSTIC, Boolean::class),

  /** Value Type that will be used for testing value serialization. */
  SERIALIZABLE_UNIT_TEST_VALUE(UserSpecificity.USER_AGNOSTIC, Any::class),
  UNIT_TEST_VALUE_ANY_TYPED(UserSpecificity.USER_AGNOSTIC, Any::class),
  CPU_LOAD(UserSpecificity.USER_AGNOSTIC, Double::class),
  ERROR_ON_SERIALIZATION(UserSpecificity.USER_AGNOSTIC, Any::class),
  AWAITING_EVENT_LISTENER(UserSpecificity.USER_AGNOSTIC, Any::class),
  AWAITABLE(UserSpecificity.USER_AGNOSTIC, Any::class),
  FUNCTION_MARKER(UserSpecificity.USER_AGNOSTIC, String::class),
  PERCENTILE_RUN_SUCCESS_RESULT(UserSpecificity.USER_AGNOSTIC, Any::class),
  DURATION_STATS(UserSpecificity.USER_AGNOSTIC, Any::class),
  URI_USER_AGNOSTIC(UserSpecificity.USER_AGNOSTIC, Any::class),
  URI_USER_SPECIFIC(UserSpecificity.USER_SPECIFIC, Any::class),
  CURL_COMMAND(UserSpecificity.USER_SPECIFIC, CurlCommand::class),
  LOG_LEVEL(UserSpecificity.USER_AGNOSTIC, LogLevel::class),
  LOG_LEVEL_LIST(UserSpecificity.USER_AGNOSTIC, Any::class),
  OUT_DATA_LINE(UserSpecificity.USER_SPECIFIC, OutDataLine::class),
  NOTE_PROCESS_UNSUCCESSFUL(UserSpecificity.USER_SPECIFIC, Any::class),
  NOTE_COUNT(UserSpecificity.USER_AGNOSTIC, Any::class),
  EVALUATED_NOTE_LINK(UserSpecificity.USER_SPECIFIC, Any::class),
  USER_AGNOSTIC_ENV_VARIABLE(UserSpecificity.USER_AGNOSTIC, Any::class),
  EXPECTED_STRING(UserSpecificity.USER_SPECIFIC, String::class),
  ACTUAL_STRING(UserSpecificity.USER_SPECIFIC, String::class),
  GENERATED_MACHINE_ID(UserSpecificity.USER_NON_IDENTIFYING, String::class),

  TEST_TYPE(UserSpecificity.USER_SPECIFIC, Any::class),
  FILE_LINE_USER_AGNOSTIC(UserSpecificity.USER_AGNOSTIC, String::class),
  VISIT_EVENT(UserSpecificity.USER_NON_IDENTIFYING, Any::class),
  KEY_IN_ANCHOR_POINT_MAP(UserSpecificity.USER_SPECIFIC, Any::class),
  VALUE_IN_ANCHOR_POINT_MAP(UserSpecificity.USER_SPECIFIC, Any::class),
  ANCHOR_POINT_IN_FRONTMATTER(UserSpecificity.USER_SPECIFIC, Any::class),
  MIN_VISITATION_TIME_MILLIS(UserSpecificity.USER_AGNOSTIC, Any::class),
  VISIT_HISTORY_EVENT(UserSpecificity.USER_SPECIFIC, Any::class),
  AUTO_UNFOCUS_MILLIS(UserSpecificity.USER_AGNOSTIC, Any::class),
  ENUM(UserSpecificity.USER_AGNOSTIC, Any::class),
  TEST_STRING(UserSpecificity.USER_SPECIFIC, Any::class),
  HTTP_REQUEST_PATH(UserSpecificity.USER_AGNOSTIC, Any::class),
  HTTP_REQUEST_METHOD(UserSpecificity.USER_AGNOSTIC, Any::class),
  HTTP_REQUEST_BODY(UserSpecificity.USER_SPECIFIC, Any::class),
  UNRESOLVED_VISIT_EVENT(UserSpecificity.USER_SPECIFIC, Any::class),
  VISIT_EVENT_TIMESTAMP(UserSpecificity.USER_AGNOSTIC, Any::class),
  DURATION(UserSpecificity.USER_AGNOSTIC, Duration::class),

  /** Has data like workspace path which is user specific. */
  THORG_BACKEND_CONFIG(UserSpecificity.USER_SPECIFIC, Any::class),

  /** Staged entry awaiting index processing. Contains user-specific file path. */
  STAGED_ENTRY(UserSpecificity.USER_SPECIFIC, Any::class),

  /** HTTP request identifier for tracing requests across logs. */
  HTTP_REQUEST_ID(UserSpecificity.USER_AGNOSTIC, String::class),

  /** SSE stream identifier (ThorgMainWebview, ThorgExtHost, etc.). */
  SSE_STREAM_ID(UserSpecificity.USER_AGNOSTIC, String::class),
}
