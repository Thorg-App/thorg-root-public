package com.sanboxUtil

import com.asgard.core.out.impl.console.SimpleConsoleOutFactory
import com.asgard.git.AsgardGitFactory
import com.asgard.git.NoOpGitConflictResolver
import com.asgard.git.internal.ThorgTestKeyProvider
import com.asgard.ssh.NonMobileDefaultSSHKeyKeyPathProvider

class SandboxFactory {
  companion object {
    val outFactory = SimpleConsoleOutFactory.standard()

    val localRepoFactoryUsingYourSSHKey =
      AsgardGitFactory.standard().localRepoFactory(
        NonMobileDefaultSSHKeyKeyPathProvider(),
        outFactory,
        NoOpGitConflictResolver(),
      )

    val localRepoFactoryUsingThorgTestSSHKey =
      AsgardGitFactory.standard().localRepoFactory(
        ThorgTestKeyProvider(),
        outFactory,
        NoOpGitConflictResolver(),
      )
  }
}
