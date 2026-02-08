package com.asgard.git

import com.asgard.core.file.Directory
import com.asgard.core.file.File
import com.asgard.core.out.OutFactory
import com.asgard.ssh.IHavePrivateKeyContent

/**
 * Responsible for providing an instance of {@link LocalRepo} that is
 * ready to be used by the application.
 *
 * Ready to be used by the application means the methods should be executing within
 * co-routines to not block the main thread if the methods were to be invoked from
 * the GUI thread.
 * */
interface LocalRepoFactory {
  /**
   * Clones the repository and returns an instance of {@link LocalRepo} that is
   * ready to be used by the application.
   *
   * @urlOfRepoToClone
   *  - Typical use case is an ssh URL of a remote repo.
   *    Example: git@github.com:thorg-dev-test-access/thorg-test-data-private.git
   *  - Also supports local file path to a local repo
   *    Example: file:///tmp/thorg-test-data-private
   * @pathWhereToClone final destination of where to clone the repository Example: /tmp/thorg-test-data-private
   *
   * On failure, @throws an [AsgardGitException] with Git failure details in the error message.
   * */
  suspend fun cloneRepo(
    urlOfRepoToClone: String,
    pathWhereToClone: String,
  ): LocalRepo

  suspend fun initializeRepo(dirToInitializeAsRepo: Directory): LocalRepo

  suspend fun cloneRepo(
    sshUrlOfRepoToClone: String,
    whereToClone: File,
  ): LocalRepo = cloneRepo(sshUrlOfRepoToClone, whereToClone.path.absoluteNormalizedPathStr)

  suspend fun cloneRepo(
    sshUrlOfRepoToClone: String,
    whereToClone: Directory,
  ): LocalRepo = cloneRepo(sshUrlOfRepoToClone, whereToClone.path.absoluteNormalizedPathStr)

  /**
   * Opens Git repository that exists at file path.
   *  In most cases this will be a repository that has been previously cloned
   *  with [LocalRepoFactory.cloneRepo]
   *
   * On failure, @throws an [AsgardGitException] with Git failure details in the error message.
   *
   *  */
  suspend fun openLocalRepo(filePath: String): LocalRepo

  suspend fun openLocalRepo(dir: Directory): LocalRepo

  /**
   *  Expected to be called upon creation, so that inner instances of factory
   *  can have a decorated instance of factory.
   *
   *  Isn't pretty but at least when we need to pass the instance of factory to
   *  other implementations, the instance we will be passing is actually decorated
   *  version of [[LocalRepoFactory]] rather than implementation without decoration
   *  (which would work, but miss out on better exception handling etc..).*/
  fun setDecoratedFactory(decoratedFactory: LocalRepoFactory)

  /** Wraps the given [LocalRepo] with a decorators. */
  fun decorate(undecorated: LocalRepo): LocalRepo
}

expect fun localRepoFactory(outFactory: OutFactory): LocalRepoFactory

expect fun localRepoFactory(
  outFactory: OutFactory,
  privateKeyContentProvider: IHavePrivateKeyContent,
): LocalRepoFactory
