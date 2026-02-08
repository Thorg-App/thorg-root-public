package com.thorg.devCli.shellWrapped.postBuild.packager.vsc.notUsed

import com.asgard.git.LocalRepo
import com.thorg.devCli.internal.env.ThorgRepoFactory
import com.thorg.devCli.internal.util.extensions.diffOriginMasterToHEAD

suspend fun main(args: Array<String>) {
  val repo = ThorgRepoFactory().thorgRootRepo()

  validateCurrentChangeIsScopedDownToAllowFiles(repo)

  repo.pushCurrentBranchToOriginRemote(autoMerge = true)
}

private suspend fun validateCurrentChangeIsScopedDownToAllowFiles(repo: LocalRepo) {
  val entireDiff = repo.diffOriginMasterToHEAD()

  val allowedFiles =
    listOf(
      "source/app/thorg-vscode/package.json",
      "source/app/thorg-vscode/package-lock.json",
    )
  // validate that the diffs end with one of the above files
  val isValid =
    entireDiff.fileChanges.all { fileDiff ->
      allowedFiles.any { fileDiff.newPath?.endsWith(it) == true }
    }

  require(isValid) {
    "The current change is not scoped down to allow files: [$allowedFiles] current file diff: [${
      entireDiff.fileChanges.joinToString(
        ", ",
      ) { it.newPath ?: it.oldPath ?: "unknown" }
    }]"
  }
}
