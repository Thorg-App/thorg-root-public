package com.thorg.devCli.internal.env

import com.asgard.core.out.OutFactory
import com.asgard.git.AsgardGitFactory
import com.asgard.git.LocalRepo
import com.asgard.git.NoOpGitConflictResolver
import com.asgard.ssh.NonMobileDefaultSSHKeyKeyPathProvider
import com.thorg.devCli.DevCliFactory

class ThorgRepoFactory(
  private val outFactory: OutFactory = DevCliFactory.outFactory,
) {
  suspend fun thorgRootRepo(): LocalRepo {
    val localRepoFactory =
      AsgardGitFactory
        .standard()
        .localRepoFactory(
          NonMobileDefaultSSHKeyKeyPathProvider(),
          outFactory,
          NoOpGitConflictResolver(),
        )

    return localRepoFactory.openLocalRepo(ThorgDirectory.root())
  }
}
