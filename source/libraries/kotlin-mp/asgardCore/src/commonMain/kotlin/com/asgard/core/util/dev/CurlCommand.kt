package com.asgard.core.util.dev

import com.asgard.core.annotation.VibedIn
import com.asgard.core.data.LLMModel

enum class HttpMethod {
  POST,
  GET,
  PUT,
  DELETE,
  PATCH,
}

/**
 * Represents a curl command for debugging and logging purposes.
 * Provides a toString() method to generate the runnable command string.
 *
 * @property url The full target URL.
 * @property method The HTTP method (e.g., "POST", "GET").
 * @property headers A map of request headers.
 * @property data The request body payload as a string (e.g., JSON). Null if no body.
 */
@VibedIn(LLMModel.Gemini_2_5)
data class CurlCommand(
  val url: String,
  val method: HttpMethod,
  val headers: Map<String, String>,
  val data: String?, // Nullable for requests without a body
) {
  /**
   * Generates the runnable curl command string.
   * Ensures proper quoting for URL, headers, and data.
   */
  override fun toString(): String {
    val commandParts = mutableListOf("curl")

    // Add method
    commandParts.add("-X ${method.name}")

    // Add headers
    headers.forEach { (key, value) ->
      // Escape single quotes within header values if necessary, though often not needed for simple cases like Content-Type
      val escapedValue = value.replace("'", "'\\''")
      commandParts.add("-H '$key: $escapedValue'")
    }

    // Add URL - enclosed in single quotes to handle potential special chars like '&'
    commandParts.add("'$url'")

    // Add data payload if present - enclosed in single quotes
    if (data != null && data.isNotEmpty()) {
      // Escape single quotes within the data payload to prevent breaking the curl command
      val escapedData = data.replace("'", "'\\''")
      commandParts.add("-d '$escapedData'")
    }

    return commandParts.joinToString(separator = " ")
  }

  companion object {
    /** Convenience factory for common POST JSON requests. */
    fun postJson(
      url: String,
      jsonData: String?,
    ): CurlCommand =
      CurlCommand(
        url = url,
        method = HttpMethod.POST,
        headers = mapOf("Content-Type" to "application/json"),
        data = jsonData,
      )
  }
}
