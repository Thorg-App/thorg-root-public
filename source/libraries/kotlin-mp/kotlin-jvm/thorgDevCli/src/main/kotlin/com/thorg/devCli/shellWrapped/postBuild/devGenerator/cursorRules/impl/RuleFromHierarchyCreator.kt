package com.thorg.devCli.shellWrapped.postBuild.devGenerator.cursorRules.impl

import com.asgard.core.file.File
import com.asgard.core.out.OutFactory
import com.thorg.core.markdown.shallowParse.impl.MarkdownUtil
import com.thorg.devCli.DevCliFactory
import com.thorg.devCli.shellWrapped.postBuild.devGenerator.cursorRules.CursorRuleGenerationRequest
import com.thorg.server.controller.thorg.api.GetNotesOperations
import com.thorg.serverInterface.data.request.GetDescendentsWithEmbedsByIdApiRequest
import com.thorg.thorg.serverInterface.data.reply.NoteApiReply

/** Responsible for creating cursor rules from hierarchy of notes.
 *
 *  To execute this expects thorg-server to be running with
 *  [thorg-vault-private](thorg://notes/lu04mezcc6h2box5ckrqfq1)
 *  in its workspace.*/
interface RuleFromHierarchyCreator {
  suspend fun create(requests: List<CursorRuleGenerationRequest>): List<File>

  companion object {
    fun standard(
      outFactory: OutFactory = DevCliFactory.outFactory,
      client: GetNotesOperations = DevCliFactory.getNotesClientFactory.noteGetClient(),
    ): RuleFromHierarchyCreator = RuleFromHierarchyCreatorImpl(outFactory, client)
  }
}

class RuleFromHierarchyCreatorImpl(
  outFactory: OutFactory,
  private val client: GetNotesOperations,
) : RuleFromHierarchyCreator {
  val out = outFactory.getOutForClass(RuleFromHierarchyCreatorImpl::class)
  val formatter = CursorRuleFormatter()

  override suspend fun create(requests: List<CursorRuleGenerationRequest>): List<File> =
    requests.map { genRequest ->
      val ruleFile = resolveRuleFileVerifyPresence(genRequest)

      val descendentsWithSelf =
        genRequest.noteId
          .map { getDescendentsWithSelf(it).descendentsWithMainNote }
          .flatten()
          .distinct()

      val frontmatterRaw = MarkdownUtil.split(ruleFile).frontmatterRaw

      val formatContent =
        formatter.formatRule(
          frontmatterRaw,
          descendentsWithSelf,
        )

      out.info("Creating rule file: $ruleFile from hierarchy of note_id=${genRequest.noteId}")

      ruleFile.writeText(formatContent)
    }

  private fun resolveRuleFileVerifyPresence(request: CursorRuleGenerationRequest): File {
    val ruleFile = request.cursorRuleDir.resolve(request.ruleName)

    if (!ruleFile.exists()) {
      throw IllegalStateException(
        "We expect [$ruleFile] to exist, with it's frontmatter configured. " +
          "We will be generating the markdown content for this file.",
      )
    }

    if (!ruleFile.name.contains("generated")) {
      throw IllegalStateException(
        "We expect [$ruleFile] to have [generated] within its file name.",
      )
    }
    return ruleFile
  }

  private suspend fun getDescendentsWithSelf(noteId: String): Response {
    val response =
      client.getDescendentsWithEmbedsById(
        GetDescendentsWithEmbedsByIdApiRequest(
          id = noteId,
        ),
      )

    val mainNote = response.notes.filter { it.note.id == noteId }.first()

    return Response(
      mainNote.note,
      response.notes.map { it.note },
    )
  }
}

data class Response(
  val mainNote: NoteApiReply,
  val descendentsWithMainNote: List<NoteApiReply>,
)
