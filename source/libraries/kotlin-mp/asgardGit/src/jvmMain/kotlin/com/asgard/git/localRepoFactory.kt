package com.asgard.git

import com.asgard.core.coroutines.dispatcherProvider
import com.asgard.core.out.OutFactory
import com.asgard.core.platform.AppRuntime
import com.asgard.ssh.IHavePrivateKeyContent
import com.asgard.ssh.NonMobileDefaultSSHKeyKeyPathProvider

actual fun localRepoFactory(outFactory: OutFactory): LocalRepoFactory =
  AsgardGitFactory(dispatcherProvider(AppRuntime.JVM_NON_MOBILE))
    .localRepoFactory(NonMobileDefaultSSHKeyKeyPathProvider(), outFactory, NoOpGitConflictResolver())

actual fun localRepoFactory(
  outFactory: OutFactory,
  privateKeyContentProvider: IHavePrivateKeyContent,
): LocalRepoFactory =
  AsgardGitFactory(dispatcherProvider(AppRuntime.JVM_NON_MOBILE))
    .localRepoFactory(privateKeyContentProvider, outFactory, NoOpGitConflictResolver())
