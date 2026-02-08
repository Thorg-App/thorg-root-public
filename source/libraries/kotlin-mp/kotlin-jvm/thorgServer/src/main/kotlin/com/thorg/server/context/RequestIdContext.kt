package com.thorg.server.context

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.context.RequestId
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.Out
import io.micronaut.http.HttpRequest
import io.micronaut.http.context.ServerRequestContext
import kotlinx.coroutines.withContext

/**
 * Attribute key for request ID in HTTP request attributes.
 * Set by RequestIdFilter.
 */
const val REQUEST_ID_ATTRIBUTE = "REQUEST_ID"

/**
 * Default request ID when not found in request attributes.
 * This should rarely happen - indicates filter didn't run.
 */
private const val UNKNOWN_REQUEST_ID = "unknown"

/**
 * [withRequestId](thorg://notes/zg4qrdzye1wtnuqclb4ly2s)
 *
 * For most usages in Micronaut see [withRequestContext]
 *
 * Wrapper function, Wraps a suspend block to add [RequestId] in coroutine context.
 *
 * [RequestId] was expected to be set by [RequestIdFilter](thorg://notes/e1ach4v7nlrmdt33655vazq)
 *
 * **Error Handling Strategy:**
 * If request ID attribute is missing (filter failed or not configured),
 * uses "unknown" as fallback to make the missing request ID more explicit
 * in logs/traces.
 *
 * Usage:
 * ```
 * @Get("/endpoint")
 * suspend fun endpoint(request: HttpRequest<*>) = withRequestId(request) {
 *   // Request ID available in coroutine context
 *   out.info("Processing")  // Auto-includes request ID
 * }
 * ```
 *
 * @param request HTTP request containing request ID in attributes
 * @param block Suspend block to execute with RequestId context
 * @return Result of block execution
 */
@AnchorPoint("anchor_point.wougl2IIfQlFZAIVfhO4zfEc.E")
suspend fun <T> withRequestId(
  request: HttpRequest<*>,
  block: suspend () -> T,
): T {
  val requestId =
    request
      .getAttribute(REQUEST_ID_ATTRIBUTE, String::class.java)
      .orElse(UNKNOWN_REQUEST_ID)

  return withContext(RequestId(requestId)) {
    block()
  }
}

/**
 * Wraps controller operations with request-scoped context and setup.
 *
 * Sets up RequestId context and performs request-level operations
 * (logging, metrics, etc.) before delegating to the handler.
 *
 * .
 */
@AnchorPoint("anchor_point.eQXvKVBqOqqH9OYI2FMTp9yb.E")
suspend fun <T> withRequestContext(
  out: Out,
  block: suspend () -> T,
): T {
  val request =
    ServerRequestContext
      .currentRequest<Any>()
      .orElseThrow { IllegalStateException("No request context available") }

  val requestId =
    request
      .getAttribute(REQUEST_ID_ATTRIBUTE, String::class.java)
      .orElse(UNKNOWN_REQUEST_ID)

  return withContext(RequestId(requestId)) {
    // Log request start - automatically includes requestId in logs
    out.debug("http_request_started") {
      listOf(
        Val(request.path, ValType.HTTP_REQUEST_PATH),
        Val(request.method, ValType.HTTP_REQUEST_METHOD),
        Val(request.body.orElse(null), ValType.HTTP_REQUEST_BODY),
      )
    }

    // We aren't performing try catch with logging here as
    // [GlobalExceptionHandler](thorg://notes/yx829ex5y25qm8ez3dl6i99) takes care of
    // unhandled exceptions globally, and we should not double log errors.
    block()
  }
}
