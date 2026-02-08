package com.asgard.git

import com.asgard.core.coroutines.DispatcherProvider
import com.asgard.core.coroutines.dispatcherProvider
import com.asgard.core.out.OutFactory
import com.asgard.core.platform.AppRuntime
import com.asgard.git.internal.*
import com.asgard.ssh.IHavePrivateKeyContent

actual class AsgardGitFactory actual constructor(
  private val dispatcherProvider: DispatcherProvider,
) {
  actual companion object {
    actual fun standard(): AsgardGitFactory = AsgardGitFactory(dispatcherProvider(AppRuntime.JVM_NON_MOBILE))
  }

  actual fun localRepoFactory(
    privateKeyHolder: IHavePrivateKeyContent,
    outFactory: OutFactory,
    gitConflictResolver: GitConflictResolver,
  ): LocalRepoFactory {
    val transportConfigCallbackSetter =
      TransportConfigCallbackSetterImpl(SshTransportConfigCallback(privateKeyHolder, outFactory))

    return localRepoFactory(transportConfigCallbackSetter, outFactory, gitConflictResolver)
  }

  fun localRepoFactory(
    transportConfigCallbackSetter: TransportConfigCallbackSetter,
    outFactory: OutFactory,
    gitConflictResolver: GitConflictResolver,
  ): LocalRepoFactoryCoRoutineDecorator {
    val decoratedLocalRepoFactory =
      LocalRepoFactoryCoRoutineDecorator(
        LocalRepoFactoryWrapExceptionDecorator(
          LocalRepoFactorySyncJVM(
            outFactory,
            dispatcherProvider,
            transportConfigCallbackSetter,
            gitConflictResolver,
          ),
        ),
        dispatcherProvider,
      )

    // Set the decorated factory so all the instances within the onion of decoration
    // will have access to the decorated instance of the factory. This is done
    // in cases where they need to pass it to other implementations.
    decoratedLocalRepoFactory.setDecoratedFactory(decoratedLocalRepoFactory)

    return decoratedLocalRepoFactory
  }
}
