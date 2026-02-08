package com.asgard.git.data

import com.asgard.core.file.File

interface GitConflictingFile {
  fun oursContent(): String

  fun theirsContent(): String

  val segments: List<GitConflictSegment>
  val file: File
}
