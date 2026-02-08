package com.thorg.server.setup.exceptionHandler

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.getLogLevel
import com.asgard.core.exception.base.isDataError
import com.asgard.core.exception.base.toUserMessage
import com.asgard.core.out.OutFactory
import com.asgard.core.out.OutInput
import com.asgard.core.out.toOutInput
import com.asgard.core.util.getStackTraceAsString
import com.asgardjvm.core.AsgardJson
import com.thorg.server.context.withRequestId
import io.micronaut.context.annotation.Primary
import io.micronaut.http.HttpRequest
import io.micronaut.http.HttpResponse
import io.micronaut.http.annotation.Produces
import io.micronaut.http.server.exceptions.ExceptionHandler
import jakarta.inject.Singleton
import kotlinx.coroutines.runBlocking

/**
 * [GlobalExceptionHandler](thorg://notes/yx829ex5y25qm8ez3dl6i99)
 *
 * GlobalExceptionHandler is responsible for:
 * - catching unhandled exceptions.
 * - logging those unhandled exceptions to out.
 * - returning 500 with exception stack trace.
 *    (returning stack trace information would be a concern if it wasn't
 *     a local server from security perspective)
 * */
@AnchorPoint("anchor_point.uJTcVTJM2eh1BXJzVL8vWl36.E")
@Produces
@Singleton
@Primary
class GlobalExceptionHandler(
  outFactory: OutFactory,
) : ExceptionHandler<Throwable, HttpResponse<*>> {
  val out = outFactory.getOutForClass(GlobalExceptionHandler::class)

  override fun handle(
    request: HttpRequest<*>,
    exception: Throwable,
  ): HttpResponse<*> {
    runBlocking {
      withRequestId(request) {
        out.log(exception.toOutInput("unhandled_exception_processed_by_GlobalExceptionHandler_in_thorg_server"))
      }
    }

    // Return a generic error response
    return HttpResponse.serverError(
      AsgardJson.toJson(
        ErrorResponse(
          message = "Internal Server Error",
          exception = getStackTraceAsString(exception),
          requestAsString = request.toString(),
          userMessage = exception.toUserMessage(),
        ),
      ),
    )
  }
}
