package com.thorg.testsetup.data

import com.thorg.core.data.environment.directories.DirectoryWorkspace

data class CopiedAndDestWorkspace(
  val copied: Copied,
  val preCopied: PreCopied,
  val workspace: DirectoryWorkspace,
)
