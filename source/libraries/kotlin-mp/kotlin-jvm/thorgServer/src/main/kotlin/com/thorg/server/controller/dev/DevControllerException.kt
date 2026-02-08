package com.thorg.server.controller.dev

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.thorg.server.context.withRequestContext
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Get
import io.micronaut.http.annotation.QueryValue

/**
 * GET /dev/throw-exception
 *
 * Dev controller for testing the global exception handler.
 * Provides endpoints that intentionally throw unhandled exceptions
 * to verify that the GlobalExceptionHandler properly catches and processes them.
 */
@Controller(com.thorg.serverInterface.ThorgServerConstants.UrlPath.Dev.ThrowException.PATH)
class DevControllerException(
  outFactory: OutFactory,
) {
  private val out: Out = outFactory.getOutForClass(DevControllerException::class)

  /**
   * Throws a DevTestException without handling it.
   * This endpoint is used to test the global exception handler.
   *
   * @param message Optional custom message for the exception (defaults to "Test exception for global handler")
   */
  @Get
  suspend fun throwException(
    @QueryValue(defaultValue = "Test exception for global handler") message: String,
  ): Unit =
    withRequestContext(out) {
      throw DevTestException(
        message,
        Val("some-value", ValType.TEST_TYPE),
      )
    }
}
