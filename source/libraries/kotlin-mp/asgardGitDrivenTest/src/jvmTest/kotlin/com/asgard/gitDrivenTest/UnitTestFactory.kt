package com.asgard.gitDrivenTest

import com.asgard.core.coroutines.dispatcherProvider
import com.asgard.core.out.LogLevelProviderImpl
import com.asgard.core.out.impl.console.SimpleConsoleOutFactory
import com.asgard.core.platform.AppRuntime
import com.asgard.git.AsgardGitFactory
import com.asgard.git.LocalRepoFactory
import com.asgard.git.NoOpGitConflictResolver
import com.asgard.git.internal.ThorgTestKeyProvider
import com.asgard.testTools.TestPathMakerV2

class UnitTestFactory {
  companion object {
    fun sshKeyKeyPathProvider() = ThorgTestKeyProvider()

    fun testPathMaker() = TestPathMakerV2()

    fun localRepoFactory(): LocalRepoFactory =
      AsgardGitFactory(dispatcherProvider(AppRuntime.JVM_NON_MOBILE))
        .localRepoFactory(sshKeyKeyPathProvider(), outFactory(), NoOpGitConflictResolver())

    fun outFactory() = SimpleConsoleOutFactory.standard(logLevelProvider = LogLevelProviderImpl())
  }
}
