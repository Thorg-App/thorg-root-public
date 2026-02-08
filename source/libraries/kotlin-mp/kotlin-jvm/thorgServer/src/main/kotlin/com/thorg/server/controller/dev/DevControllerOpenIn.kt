package com.thorg.server.controller.dev

import com.asgard.core.file.file
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.asgard.core.processRunner.ProcessRunner
import com.thorg.server.context.withRequestContext
import com.thorg.server.controller.dev.opener.impl.IntelliJOpener
import com.thorg.server.controller.dev.opener.impl.VSCodeOpener
import io.micronaut.http.HttpResponse
import io.micronaut.http.annotation.*
import kotlinx.coroutines.CancellationException
import java.util.regex.Matcher
import java.util.regex.Pattern

/** [DevController OpenIn](thorg://notes/q3sehbe4jxljanbhcjql3xf) */
@Controller(com.thorg.serverInterface.ThorgServerConstants.UrlPath.Dev.OpenIn.PATH)
class DevControllerOpenIn(
  outFactory: OutFactory,
) {
  private val out: Out = outFactory.getOutForClass(DevControllerOpenIn::class)
  private val processRunner: ProcessRunner = ProcessRunner.standard(outFactory)

  /** These values will be part of the URL to open  */
  val editorsMap =
    mapOf(
      "intellij" to IntelliJOpener(processRunner),
      "vscode" to VSCodeOpener(processRunner),
    )

  @Get("/{editor}")
  suspend fun openInEditor(
    @PathVariable editor: String,
    @QueryValue path: String,
  ): HttpResponse<String> =
    withRequestContext(out) {
      val resolvedPath = expandEnvVars(path)
      val opener = editorsMap[editor.lowercase()]
      if (opener != null) {
        if (!file(resolvedPath).exists()) {
          out.info("File=[$resolvedPath] does NOT exist.")
          return@withRequestContext HttpResponse.badRequest("File=[$resolvedPath] does NOT exist.")
        }

        try {
          out.info("Opening file=[$resolvedPath] in editor=[$editor]")
          opener.openFile(resolvedPath)
          out.info("Opened file=[$resolvedPath] in editor=[$editor]")

          HttpResponse.ok("Opened $resolvedPath in $editor")
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          out.error("Error opening $resolvedPath in $editor")

          return@withRequestContext HttpResponse.serverError("Failed to open $resolvedPath in $editor")
        }
      } else {
        HttpResponse.badRequest("Editor '$editor' not supported")
      }
    }

  private fun expandEnvVars(text: String): String {
    val pattern = Pattern.compile("\\$\\{([A-Za-z0-9_]+)(:?[^}]*)?\\}")
    val matcher = pattern.matcher(text)
    val sb = StringBuffer()
    while (matcher.find()) {
      val envVar = matcher.group(1)
      val modifier = matcher.group(2) ?: ""
      val value = System.getenv(envVar)
      if (value == null) {
        if (modifier.startsWith(":?")) {
          throw RuntimeException("Environment variable $envVar is not set")
        } else {
          matcher.appendReplacement(sb, "")
        }
      } else {
        matcher.appendReplacement(sb, Matcher.quoteReplacement(value))
      }
    }
    matcher.appendTail(sb)
    return sb.toString()
  }
}
