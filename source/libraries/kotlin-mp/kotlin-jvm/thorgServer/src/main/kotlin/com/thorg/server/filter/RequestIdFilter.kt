package com.thorg.server.filter

import com.asgard.core.annotation.AnchorPoint
import com.thorg.core.util.impl.getRandomAlphaNumericIdString
import com.thorg.server.context.REQUEST_ID_ATTRIBUTE
import io.micronaut.core.order.Ordered
import io.micronaut.http.HttpRequest
import io.micronaut.http.MutableHttpResponse
import io.micronaut.http.annotation.Filter
import io.micronaut.http.filter.HttpServerFilter
import io.micronaut.http.filter.ServerFilterChain
import org.reactivestreams.Publisher

/**
 * [thorgServer/RequestIdFilter](thorg://notes/e1ach4v7nlrmdt33655vazq)
 *
 * Generates and attaches a unique request ID to each HTTP request.
 *
 * Request ID is stored in request attributes for later retrieval by
 * withRequestId() helper in controllers.
 *
 * **Filter Ordering:**
 * Runs with HIGHEST_PRECEDENCE to ensure request ID is available
 * before any other filters that might log.
 */
@AnchorPoint("anchor_point.DBsg61odWyhsECULU8Ap0eLJ.E")
@Filter("/**")
class RequestIdFilter :
  HttpServerFilter,
  Ordered {
  override fun doFilter(
    request: HttpRequest<*>,
    chain: ServerFilterChain,
  ): Publisher<MutableHttpResponse<*>> {
    // When the client starts setting request ID we will only want to generate one
    // if it's not already set in the header, for now our client does NOT
    // set the request ID so we always generate a new one.
    val requestId = "req_id." + getRandomAlphaNumericIdString()

    request.setAttribute(REQUEST_ID_ATTRIBUTE, requestId)

    return chain.proceed(request)
  }

  /**
   * Run this filter before all others to ensure request ID
   * is available for logging in subsequent filters.
   */
  override fun getOrder(): Int = Ordered.HIGHEST_PRECEDENCE
}
