package com.thorg.git

import com.asgard.core.file.directory
import com.sanboxUtil.SandboxFactory

suspend fun main(args: Array<String>) {
  val repo =
    SandboxFactory.localRepoFactoryUsingYourSSHKey.openLocalRepo(
      directory("/Users/nickolaykondratyev/git_repos/repo1"),
    )
  repo.initAndUpdateSubmodulesRecursively()

  val branches = repo.getBranchesOriginatingFromCommit("190790b")
  println(branches)
}
