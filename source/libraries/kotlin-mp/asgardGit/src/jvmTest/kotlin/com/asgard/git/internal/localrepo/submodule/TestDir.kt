package com.asgard.git.internal.localrepo.submodule

import com.asgard.core.file.Directory

open class TestDir(
  public val dir: Directory,
) {
  val repoNameFile = dir.resolve("repo_name.txt")
}
