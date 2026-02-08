package com.asgard.testTools.kotlinScript

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.AsgardBaseException
import kotlin.time.Duration

/**
 * Thrown when a Kotlin script execution exceeds the specified timeout.
 */
class KotlinScriptTimeoutException(
  timeout: Duration,
  scriptSnippet: String,
) : AsgardBaseException(
    "Kotlin script execution timed out",
    Val(timeout, ValType.DURATION, "timeout"),
    Val(scriptSnippet, ValType.STRING_USER_AGNOSTIC, "scriptSnippet"),
  ) {
  override val shouldOmitStackTraceFromLogging: Boolean = true
}
