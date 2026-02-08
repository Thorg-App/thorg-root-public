package com.thorg.server.controller.dev

import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.thorg.server.context.withRequestContext
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Get
import io.micronaut.http.annotation.QueryValue
import java.util.concurrent.ConcurrentHashMap

/**
 * GET /dev/benchmark-turnaround
 *
 * Dev controller for benchmarking turnaround time of calling the controller.
 * Returns a string of the specified character count, caching results for repeated requests.
 *
 * Example: `curl "http://localhost:7567/dev/benchmark-turnaround?charCount=1000"`
 */
@Controller(com.thorg.serverInterface.ThorgServerConstants.UrlPath.Dev.BenchmarkTurnaround.PATH)
class DevControllerBenchmarkTurnaround(
  outFactory: OutFactory,
) {
  private val out: Out = outFactory.getOutForClass(DevControllerBenchmarkTurnaround::class)

  companion object {
    /** Cache of generated strings by character count. */
    private val stringCache = ConcurrentHashMap<Int, String>()
  }

  /**
   * Returns a string of the specified character count.
   * Uses caching to avoid regenerating the same string multiple times.
   *
   * @param charCount The number of characters to return (defaults to 100)
   */
  @Get
  suspend fun getBenchmarkString(
    @QueryValue(defaultValue = "100") charCount: Int,
  ): String =
    withRequestContext(out) {
      stringCache.getOrPut(charCount) {
        generateString(charCount)
      }
    }

  private fun generateString(charCount: Int): String {
    val sb = StringBuilder(charCount)
    for (i in 0 until charCount) {
      sb.append('x')
    }
    return sb.toString()
  }
}
