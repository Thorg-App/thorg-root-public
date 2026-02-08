package com.asgard.core.out

import com.asgard.core.annotation.AnchorPoint

/**
 * This exists since we are using libraries on client side that do
 * not support all of our levels.
 *
 * [WinstonDailyRotatingFileSink simplified-log-levels](thorg://notes/5lhs4xl5dv122k3qsud89oq)
 * */
@AnchorPoint("anchor_point.FO00VxQFR4ddCfYS080eTof5.E")
enum class SimplifiedLogLevel {
  DEBUG,
  INFO,
  WARN,
  ERROR,
}

/**
 * [LogLevel](thorg://notes/ldfvrva5dgyhmyhalmg3tij)
 * */
@AnchorPoint("anchor_point.X5XaTPxtLAVdUVPeFDUXe6rx.E")
enum class LogLevel(
  val logLevelNumValue: Int,
  val isIssue: Boolean,
  val simplifiedLogLevel: SimplifiedLogLevel,
) {
  TRACE(5, false, SimplifiedLogLevel.DEBUG),
  DEBUG(10, false, SimplifiedLogLevel.DEBUG),

  /** Level that would include more chatter logs such as event emission. */
  INFO_CHATTER(17, false, SimplifiedLogLevel.DEBUG),

  /** Not as chatty as INFO_CHATTER but more verbose than typical info. */
  INFO_VERBOSE(18, false, SimplifiedLogLevel.INFO),
  INFO(20, false, SimplifiedLogLevel.INFO),
  INFO_HIGHLIGHT(21, false, SimplifiedLogLevel.INFO),

  /**
   * Example usage: Error with users data rather than the application.
   * */
  DATA_ERROR(25, true, SimplifiedLogLevel.INFO),
  WARN(30, true, SimplifiedLogLevel.WARN),
  ERROR(40, true, SimplifiedLogLevel.ERROR),
  FATAL(50, true, SimplifiedLogLevel.ERROR),
  ;

  fun shouldWeLog(logLevel: LogLevel): Boolean = (logLevel.logLevelNumValue >= this.logLevelNumValue)

  fun isErrorLevel(): Boolean =
    this.simplifiedLogLevel == SimplifiedLogLevel.ERROR ||
      this.logLevelNumValue >= LogLevel.ERROR.logLevelNumValue

  companion object {
    val MOST_INCLUSIVE_LOG_LEVEL_VALUE = TRACE
  }
}
