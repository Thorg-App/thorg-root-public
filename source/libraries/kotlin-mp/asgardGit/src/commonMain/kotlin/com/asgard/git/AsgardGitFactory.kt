package com.asgard.git

import com.asgard.core.coroutines.DispatcherProvider
import com.asgard.core.out.OutFactory
import com.asgard.ssh.IHavePrivateKeyContent

expect class AsgardGitFactory(
  dispatcherProvider: DispatcherProvider,
) {
  companion object {
    fun standard(): AsgardGitFactory
  }

  fun localRepoFactory(
    privateKeyHolder: IHavePrivateKeyContent,
    outFactory: OutFactory,
    gitConflictResolver: GitConflictResolver,
  ): LocalRepoFactory
}
