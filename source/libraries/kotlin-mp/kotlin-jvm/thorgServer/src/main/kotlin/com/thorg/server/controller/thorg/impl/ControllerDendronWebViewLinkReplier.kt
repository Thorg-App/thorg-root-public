package com.thorg.server.controller.thorg.impl

import com.asgard.core.annotation.AnchorPoint
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.file.File
import com.asgard.core.file.file
import com.asgard.core.out.OutFactory
import com.asgard.core.processRunner.ProcessRunner
import com.thorg.core.kernel.ThorgKernel
import com.thorg.server.context.withRequestContext
import com.thorg.serverInterface.ThorgServerConstants
import io.micronaut.http.HttpResponse
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Get
import io.micronaut.http.annotation.PathVariable

/**
 * [ControllerDendronWebViewLinkReplier](thorg://notes/vl74tnpj58txceraswwwqfy)
 *
 * Controller that allows us to respond to calls like
 *
 * http://localhost:7567/notes/{id}
 */
@AnchorPoint("anchor_point.KRK8L46LGrEjT9USWVgJ5dXR.E")
@Controller(ThorgServerConstants.UrlPath.Notes.GetDendronWebviewLink.PATH)
class ControllerDendronWebViewLinkReplier(
  private val thorgKernel: ThorgKernel,
  outFactory: OutFactory,
) {
  private val out = outFactory.getOutForClass(ControllerDendronWebViewLinkReplier::class)
  private val processRunner = ProcessRunner.standard(outFactory)

  /**
   * HTTP calls like this:
   * http://localhost:7567/notes/{id}
   *
   * Currently, will open the corresponding note in VSCode.
   *
   * Enables to use http://localhost:7567/notes/{id} without rebuilding the web-view.
   */
  @Get("/{noteId}")
  suspend fun getDendronWebViewLink(
    @PathVariable noteId: String,
  ): HttpResponse<Any> =
    withRequestContext(out) {
      out.info("Got note id", Val(noteId, ValType.NOTE_ID))

      val note = thorgKernel.workspace().noteIdIndex.getById(noteId)

      val vsCodeCli = file("/usr/local/bin/code")

      if (!vsCodeCli.exists()) {
        vsCodeCliNotFound(vsCodeCli)
      } else if (note == null) {
        noteNotFound(noteId)
      } else {
        processRunner.runProcess(
          vsCodeCli.absoluteNormalizedPathStr,
          "--reuse-window",
          note.fullFilePathStr,
        )

        HttpResponse.ok("Opened note in VS Code: ${note.fullFilePathStr}. You can close this browser tab.")
      }
    }

  private suspend fun vsCodeCliNotFound(vsCodeCli: File): HttpResponse<Any> {
    out.error(
      "VS Code CLI not found, Make sure you have VSCode installed." +
        "Refer to https://code.visualstudio.com/docs/editor/command-line",
      Val(vsCodeCli.path, ValType.FILE_PATH_STRING),
    )

    return HttpResponse.serverError("VS Code CLI not found at ${vsCodeCli.path}")
  }

  private suspend fun noteNotFound(noteId: String): HttpResponse<Any> {
    out.dataError("Note not found for note id.", Val(noteId, ValType.NOTE_ID))

    return HttpResponse.notFound("Note not found for id=$noteId")
  }
}
