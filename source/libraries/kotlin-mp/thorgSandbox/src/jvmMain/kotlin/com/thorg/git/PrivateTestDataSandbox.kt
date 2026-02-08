package com.thorg.git

import com.asgard.core.file.file
import com.asgard.git.LocalRepo
import com.asgard.testTools.TestPathMaker
import com.sanboxUtil.SandboxFactory.Companion.localRepoFactoryUsingThorgTestSSHKey

suspend fun main(args: Array<String>) {
  val sshPrivateRepo = "git@github.com:thorg-dev-test-access/thorg-test-data-private.git"
  val locallyClonedRepoDir =
    TestPathMaker.getBrandNewFolderInTmpDir().toDirectory()

  val localPath = "/tmp/thorg-test-data-private-sandbox-clone"

  val localRepo: LocalRepo
  if (file(localPath).exists()) {
    localRepo = localRepoFactoryUsingThorgTestSSHKey.openLocalRepo(localPath)
  } else {
    localRepo =
      localRepoFactoryUsingThorgTestSSHKey.cloneRepo(
        sshPrivateRepo,
        localPath,
      )
  }

  val branches = localRepo.getBranchesOriginatingFromCommit("4bd1e93")

  println(branches)
}
