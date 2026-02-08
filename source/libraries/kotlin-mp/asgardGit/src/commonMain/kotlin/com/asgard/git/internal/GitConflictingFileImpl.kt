package com.asgard.git.internal

import com.asgard.core.extensions.joinLines
import com.asgard.core.file.File
import com.asgard.git.data.GitConflictSegment
import com.asgard.git.data.GitConflictingFile
import com.asgard.git.data.WhoToFavorInConflict

data class GitConflictingFileImpl(
  override val segments: List<GitConflictSegment>,
  override val file: File,
) : GitConflictingFile {
  override fun oursContent(): String = getOneSideOfContent(WhoToFavorInConflict.OURS)

  override fun theirsContent(): String = getOneSideOfContent(WhoToFavorInConflict.THEIRS)

  private fun getOneSideOfContent(whoToFavor: WhoToFavorInConflict): String =
    segments
      .map { it.reconstructOneSide(whoToFavor) }
      .flatten()
      .joinLines()
}
