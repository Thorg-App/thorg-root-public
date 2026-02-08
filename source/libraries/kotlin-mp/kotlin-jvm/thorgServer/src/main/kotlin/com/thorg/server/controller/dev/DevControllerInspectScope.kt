package com.thorg.server.controller.dev

import com.asgard.core.out.OutFactory
import com.thorg.server.context.withRequestContext
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Get
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.Job
import kotlin.coroutines.coroutineContext

/**
 * ```
 * curl http://localhost:7567/dev/inspect-scope | jq
 * ```
 * */
@Controller(com.thorg.serverInterface.ThorgServerConstants.UrlPath.Dev.InspectScope.PATH)
class DevControllerInspectScope(
  outFactory: OutFactory,
) {
  private val out = outFactory.getOutForClass(DevControllerInspectScope::class)

  @Get
  suspend fun inspectScope(): Map<String, Any> =
    withRequestContext(out) {
      val context = coroutineContext
      val job = context[Job]

      val result = mutableMapOf<String, Any>()

      // Job information
      result["job"] =
        if (job != null) {
          mapOf(
            "class" to job::class.simpleName.toString(),
            "isActive" to job.isActive,
            "isCompleted" to job.isCompleted,
            "isCancelled" to job.isCancelled,
          )
        } else {
          "No Job found"
        }

      // Parent job info
      result["parentJob"] = job?.parent?.let { parent ->
        mapOf(
          "class" to parent::class.simpleName.toString(),
        )
      } ?: "No parent"

      // Count children
      var childCount = 0
      job?.children?.forEach { childCount++ }
      result["activeChildren"] = childCount

      // Dispatcher
      result["dispatcher"] = context[CoroutineDispatcher]?.toString() ?: "Default"

      // Coroutine name
      result["name"] = context[CoroutineName]?.name ?: "Unnamed"

      // Exception handler
      result["hasExceptionHandler"] = (context[CoroutineExceptionHandler] != null)

      result
    }
}
