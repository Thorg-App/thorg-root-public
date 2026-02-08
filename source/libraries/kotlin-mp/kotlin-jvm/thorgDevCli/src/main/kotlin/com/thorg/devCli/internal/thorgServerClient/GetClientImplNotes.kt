package com.thorg.devCli.internal.thorgServerClient

import com.asgard.core.annotation.LLMAssisted
import com.asgard.core.data.LLMModel
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.out.OutFactory
import com.asgard.core.util.dev.CurlCommand
import com.asgard.core.util.env
import com.asgardjvm.core.AsgardJson
import com.thorg.devCli.DevCliFactory
import com.thorg.server.controller.thorg.api.GetNotePreviewsOperations
import com.thorg.server.controller.thorg.api.GetNotesOperations
import com.thorg.server.controller.thorg.data.EmptyAllPreviewsRequest
import com.thorg.serverClient.noteClient.GetClientNotes
import com.thorg.serverInterface.ThorgServerConstants.UrlPath.NotePreviews
import com.thorg.serverInterface.ThorgServerConstants.UrlPath.Notes
import com.thorg.serverInterface.ThorgServerConstants.UrlPath.Notes.Get
import com.thorg.serverInterface.data.request.*
import com.thorg.thorg.serverInterface.data.reply.NotesApiReply
import com.thorg.thorg.serverInterface.data.reply.NotesPreviewApiReply
import io.micronaut.http.HttpRequest
import io.micronaut.http.MediaType
import io.micronaut.http.annotation.Body
import io.micronaut.http.client.HttpClient
import io.micronaut.http.uri.UriBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL

class GetNotesClientFactory(
  private val outFactory: OutFactory = DevCliFactory.outFactory,
) {
  fun noteGetClient(): GetNotesOperations =
    GetClientImplNotes(
      HttpGetNotesCaller(outFactory),
    )

  fun previewGetClient(): GetNotePreviewsOperations =
    GetNotePreviewClientImpl(
      HttpGetNotesCaller(outFactory),
    )
}

private class GetNotePreviewClientImpl(
  private val httpGetNotesCaller: HttpGetNotesCaller,
) : GetNotePreviewsOperations {
  override suspend fun allPreviews(
    @Body emptyRequest: EmptyAllPreviewsRequest,
  ): NotesPreviewApiReply =
    httpGetNotesCaller.callGetNotesPreviewThorgServer(
      NotePreviews.Get.Suffix.ALL,
      emptyRequest,
    )

  override suspend fun bySearch(searchApiRequest: SearchApiRequest): NotesPreviewApiReply =
    httpGetNotesCaller.callGetNotesPreviewThorgServer(
      NotePreviews.Get.Suffix.BY_SEARCH,
      searchApiRequest,
    )

  override suspend fun byLookup(lookupApiRequest: LookupApiRequest): NotesPreviewApiReply =
    httpGetNotesCaller.callGetNotesPreviewThorgServer(
      NotePreviews.Get.Suffix.BY_LOOKUP,
      lookupApiRequest,
    )
}

/** Responsible for implementing the [GetClientNotes] interface and routing the calls
 * to [HttpGetNotesCaller] */
private class GetClientImplNotes(
  private val httpGetNotesCaller: HttpGetNotesCaller,
) : GetNotesOperations {
  override suspend fun byExactName(request: ByExactNameApiRequest): NotesApiReply =
    httpGetNotesCaller.callGetNotesThorgServer(
      Get.Suffix.BY_EXACT_NAME,
      request,
    )

  override suspend fun all(): NotesApiReply =
    httpGetNotesCaller.callGetNotesThorgServer(
      Get.Suffix.ALL,
      Unit,
    )

  override suspend fun byId(byIdApiRequest: ByIdApiRequest): NotesApiReply =
    httpGetNotesCaller.callGetNotesThorgServer(
      Get.Suffix.BY_ID,
      byIdApiRequest,
    )

  override suspend fun getChildren(getChildrenApiRequest: GetChildrenApiRequest): NotesApiReply =
    httpGetNotesCaller.callGetNotesThorgServer(
      Get.Suffix.CHILDREN_BY_EXACT_NAME,
      getChildrenApiRequest,
    )

  override suspend fun getDescendentsById(request: GetDescendentsByIdApiRequest): NotesApiReply =
    httpGetNotesCaller.callGetNotesThorgServer(
      Get.Suffix.DESCENDENTS_BY_ID,
      request,
    )

  override suspend fun getDescendentsWithEmbedsById(request: GetDescendentsWithEmbedsByIdApiRequest): NotesApiReply =
    httpGetNotesCaller.callGetNotesThorgServer(
      Get.Suffix.DESCENDENTS_WITH_EMBEDS_BY_ID,
      request,
    )

  override suspend fun byPath(request: ByPathApiRequest): NotesApiReply =
    httpGetNotesCaller.callGetNotesThorgServer(
      Get.Suffix.BY_PATH,
      request,
    )
}

/** Responsible for making an actual call to thorg server from our dev CLI tooling. */
@LLMAssisted(
  [LLMModel.Claude_3_7],
)
private class HttpGetNotesCaller(
  outFactory: OutFactory,
  private val baseUrl: String =
    "http://localhost:${env("THORG_SERVER_PORT")}",
) {
  private val httpClient = HttpClient.create(URL(baseUrl))
  private val out = outFactory.getOutForClass(HttpGetNotesCaller::class)

  companion object {
    private object PathStartAndResponseType {
      val forNoteGet =
        PathWithoutSuffixAndResponseType(
          Notes.Get.Companion.PATH,
          NotesApiReply::class.java,
        )

      val forPreviewGet =
        PathWithoutSuffixAndResponseType(
          NotePreviews.Get.PATH,
          NotesPreviewApiReply::class.java,
        )
    }
  }

  suspend fun <TRequest : Any> callGetNotesThorgServer(
    suffix: String,
    request: TRequest,
  ): NotesApiReply = callGetNotesImpl(suffix, request, PathStartAndResponseType.forNoteGet)

  suspend fun <TRequest : Any> callGetNotesPreviewThorgServer(
    suffix: String,
    request: TRequest,
  ): NotesPreviewApiReply = callGetNotesImpl(suffix, request, PathStartAndResponseType.forPreviewGet)

  private suspend fun <TRequest : Any, TResponse> callGetNotesImpl(
    suffix: String,
    request: TRequest,
    pathWithoutSuffixAndResponseType: PathWithoutSuffixAndResponseType<TResponse>,
  ): TResponse {
    val uri =
      UriBuilder
        .of(pathWithoutSuffixAndResponseType.urlPathWithoutSuffix)
        .path(suffix)
        .build()

    val requestJson = if (request is Unit) null else AsgardJson.toJson(request)

    out.infoVerbose(
      "calling_thorg_server",
      Val(request, ValType.OBJ_SERVER_REQUEST),
      Val(uri, ValType.URI_USER_AGNOSTIC),
      Val(
        CurlCommand.postJson(
          "${baseUrl}$uri",
          requestJson,
        ),
        ValType.CURL_COMMAND,
      ),
    )

    return withContext(Dispatchers.IO) {
      httpClient
        .toBlocking()
        .exchange(
          HttpRequest
            .POST(uri, request)
            .contentType(MediaType.APPLICATION_JSON),
          pathWithoutSuffixAndResponseType.responseType,
        ).body()
    }
  }
}

private data class PathWithoutSuffixAndResponseType<TResponse>(
  val urlPathWithoutSuffix: String,
  val responseType: Class<TResponse>,
)
