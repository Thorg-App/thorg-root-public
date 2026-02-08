package com.thorg.core.orchestration.events.data

import com.asgard.core.out.LogLevel
import com.asgard.core.out.data.LogLine
import com.thorg.core.orchestration.events.EventType
import kotlinx.serialization.Serializable

/**
 * Event emitted when a log message at [LogLevel.ERROR] or [LogLevel.FATAL] is recorded.
 *
 * Enables error notification systems to react to logged errors,
 * such as displaying notifications in the UI or triggering alerts.
 *
 * Note: [LogLevel.DATA_ERROR] does NOT trigger this event, as it represents
 * user data issues rather than application errors.
 */
@Serializable
class ErrorLoggedEvent(
  /** The full log line data including message, values, timestamp, etc. */
  val logLine: LogLine,
) : Event(EventType.ErrorLogged)
