package com.thorg.core.git.conflict

import com.asgard.core.data.value.Val
import com.asgard.core.file.File
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.asgard.core.serialization.yaml.InternalYamlMap
import com.asgard.git.GitConflictResolver
import com.asgard.git.data.GitConflictingFile
import com.asgard.git.exception.AsgardGitCouldNotResolveConflictsException
import com.asgard.git.internal.GitConflictingFileParser
import com.thorg.core.extensions.isMarkdownExtension
import com.thorg.core.markdown.shallowParse.impl.FrontMatterAndMarkdown
import com.thorg.core.markdown.shallowParse.impl.FrontMatterProcessor

private data class RecreatedSides(
  val oursRecreated: FrontMatterAndMarkdown,
  val theirsRecreated: FrontMatterAndMarkdown,
)

class ThorgGitNoteConflictResolver(
  private val frontMatterProcessor: FrontMatterProcessor,
  outFactory: OutFactory,
) : GitConflictResolver {
  private val out: Out = outFactory.getOutForClass(ThorgGitNoteConflictResolver::class)
  private val conflictParser = GitConflictingFileParser()
  private val gitConflictingFileUtil = GitConflictingFileUtil()

  override suspend fun resolveConflicts(file: File): String {
    if (!file.isMarkdownExtension()) {
      return file.readText()
    }

    return resolveMarkdownFile(file)
  }

  private suspend fun resolveMarkdownFile(file: File): String {
    try {
      val conflictingFile = conflictParser.parse(file)

      val recreatedSides = recreatedSides(conflictingFile, file)

      val mergedFrontMatter = getMergedFrontMatter(recreatedSides)

      return frontMatterProcessor.rejoin(
        mergedFrontMatter,
        gitConflictingFileUtil.getMarkdownPartOfConflict(conflictingFile),
      )
    } catch (exc: AsgardGitCouldNotResolveConflictsException) {
      out.info("Could not auto resolve conflicts, will write file with conflicts", Val(file))

      return file.readText()
    }
  }

  private fun getMergedFrontMatter(recreatedSides: RecreatedSides): InternalYamlMap {
    val combinedFrontMatterKeys =
      recreatedSides.oursRecreated.frontMatterMap.value.keys
        .union(recreatedSides.theirsRecreated.frontMatterMap.value.keys)

    return NoteFrontMatterMerger(
      recreatedSides.oursRecreated.frontMatterMap,
      recreatedSides.theirsRecreated.frontMatterMap,
      combinedFrontMatterKeys,
    ).combine()
  }

  private fun recreatedSides(
    conflictingFile: GitConflictingFile,
    file: File,
  ): RecreatedSides =
    RecreatedSides(
      frontMatterProcessor.splitParseFrontMatter(
        conflictingFile.oursContent(),
        file,
      ),
      frontMatterProcessor.splitParseFrontMatter(
        conflictingFile.theirsContent(),
        file,
      ),
    )
}
