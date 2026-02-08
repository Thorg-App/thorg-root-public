package com.asgard.git.internal.localrepo.submodule

import com.asgard.core.platform.SimplifiedOS

data class SubmoduleTestRepo(
  val url: String,
) {
  /** Expected contents of repo_name.txt file. */
  val repoNameExpectedFileContent: String
    get() {
      val extractedName =
        url
          .substringAfterLast(SimplifiedOS.CURRENT.fileSeparator)
          .substringBefore(".git")
      // Append new line since IntelliJ auto adds new line if you open the file
      // instead of fighting with IntelliJ we just add the new line.
      return extractedName + "\n"
    }
}
