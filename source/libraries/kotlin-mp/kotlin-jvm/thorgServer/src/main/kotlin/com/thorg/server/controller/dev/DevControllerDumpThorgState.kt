package com.thorg.server.controller.dev

import com.asgard.core.out.OutFactory
import com.fasterxml.jackson.databind.node.ObjectNode
import com.thorg.core.data.core.Note
import com.thorg.core.index.nameIndex.NoteNameIndexSize
import com.thorg.core.kernel.ThorgKernel
import com.thorg.server.context.withRequestContext
import com.thorg.server.controller.dev.NoteNameIndexSizeSerdeable.Companion.toSerdeable
import com.thorg.server.controller.dev.impl.Concern
import com.thorg.server.controller.dev.impl.ConcernAnalyzer
import com.thorg.server.controller.dev.impl.DumpLuceneIndexAction
import com.thorg.serverInterface.ThorgServerConstants
import io.micronaut.http.HttpResponse
import io.micronaut.http.annotation.Controller
import io.micronaut.http.annotation.Get
import io.micronaut.serde.annotation.Serdeable

@Serdeable
data class NoteCountPerVault(
  val totalCount: Int,
  val vaultToCount: Map<String, Int>,
)

/**
 * Non @Serdeable: not meant to be used directly into the output.*/
data class DumpLuceneIndexActionResponse(
  val luceneDocuments: List<ObjectNode>,
  val noteIdToNoteMap: Map<String, Note>,
  val luceneIndexDump: LuceneIndexDump,
  val noteIdToNoteMapDump: NoteIdToNoteMapDump,
)

@Serdeable
data class NoteIdToNoteMapDump(
  val noteIdToNoteMapSize: Int,
)

@Serdeable
data class LuceneIndexDump(
  val luceneIndexDir: String,
  val documentsDumped: DocumentsDumped,
) {
  @Serdeable
  data class DocumentsDumped(
    val location: String,
    val count: Int,
  )
}

@Serdeable
data class DumpThorgStateSuccessResponse(
  val workspace: String,
  val noteCountPerVault: NoteCountPerVault,
  val luceneIndexDump: LuceneIndexDump,
  val noteIdToNoteMapDump: NoteIdToNoteMapDump,
  val noteNameIndexSize: NoteNameIndexSizeSerdeable,
  val concerns: List<Concern>,
)

@Serdeable
data class NoteNameIndexSizeSerdeable(
  val directIdxSize: Int,
  val childIdxSize: Int,
) {
  companion object {
    fun NoteNameIndexSize.toSerdeable() =
      NoteNameIndexSizeSerdeable(
        directIdxSize = directIdxSize,
        childIdxSize = childIdxSize,
      )
  }
}

/**
 * Use the following bash env command to call this:
 * ```
 * thorg_dev.server.api.dev.dump-thorg-state | jq
 * ```
 * */
@Controller(ThorgServerConstants.UrlPath.Dev.DumpThorgState.PATH)
class DevControllerDumpThorgState(
  private val thorgKernel: ThorgKernel,
  private val outFactory: OutFactory,
) {
  private val out = outFactory.getOutForClass(DevControllerDumpThorgState::class)

  @Get
  suspend fun dumpThorgState(): HttpResponse<DumpThorgStateSuccessResponse> =
    withRequestContext(out) {
      val luceneDumpResponse = luceneIndexDump()

      val concerns =
        ConcernAnalyzer(
          thorgKernel,
          luceneDumpResponse.noteIdToNoteMap,
          luceneDumpResponse.luceneDocuments,
        ).analyzeAndGiveWellFormedConcerns()

      val response =
        DumpThorgStateSuccessResponse(
          workspacePath(),
          noteCountPerVault(),
          luceneIndexDump = luceneDumpResponse.luceneIndexDump,
          noteIdToNoteMapDump = luceneDumpResponse.noteIdToNoteMapDump,
          noteNameIndexSize(),
          concerns = concerns,
        )

      HttpResponse.ok(
        response,
      )
    }

  private suspend fun noteCountPerVault(): NoteCountPerVault {
    val mapCounts =
      thorgKernel.workspace().getVaults().associate {
        it.name to it.noteCandidateFiles().size
      }

    return NoteCountPerVault(
      totalCount = mapCounts.values.sum(),
      mapCounts,
    )
  }

  private suspend fun luceneIndexDump() =
    DumpLuceneIndexAction(
      thorgKernel,
      outFactory,
    ).dumpLuceneIndex()

  private fun workspacePath() = thorgKernel.workspace().directoryWorkspace.absoluteNormalizedPathStr

  private suspend fun noteNameIndexSize() =
    thorgKernel
      .workspace()
      .noteNameIndex()
      .size()
      .toSerdeable()
}
