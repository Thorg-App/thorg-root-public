package com.asgard.git.internal

import com.asgard.core.coroutines.DispatcherProvider
import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.core.file.Directory
import com.asgard.core.out.LogLevel
import com.asgard.core.out.Out
import com.asgard.core.out.OutFactory
import com.asgard.core.util.verify
import com.asgard.git.GitConflictResolver
import com.asgard.git.LocalRepo
import com.asgard.git.LocalRepoFactory
import com.asgard.git.exception.AsgardGitException
import kotlinx.coroutines.CancellationException
import org.eclipse.jgit.api.Git
import java.io.File

/**
 * JVM Sync implementation of [LocalRepoFactory]
 *
 * Some references on using JGit with SSH keys:
 * - https://dzone.com/articles/accessing-git-repos-with-java-using-ssh-keys
 *
 * To test in CLI, cloning a repository using non-default SSH key run the following command:
 *
 * <pre>
 * GIT_SSH_COMMAND="ssh -i ${THORG_VAULT}/assets/ssh-keys/thorg-dev-test-access/id_rsa" git clone git@github.com:thorg-dev-test-access/thorg-test-data-private.git
</pre> *
 *
 *
 * Edge cases to test:
 * - TODO: SSH file key has incorrect access rights (meaning wrong 'chmod' access rights)
 */
class LocalRepoFactorySyncJVM(
  private val outFactory: OutFactory,
  private val dispatcherProvider: DispatcherProvider,
  private val transportConfigCallbackSetter: TransportConfigCallbackSetter,
  private val gitConflictResolver: GitConflictResolver,
) : LocalRepoFactory {
  private val out: Out = outFactory.getOutForClass(LocalRepoFactorySyncJVM::class)
  private var decoratedFactory: LocalRepoFactory? = null

  override fun setDecoratedFactory(decoratedFactory: LocalRepoFactory) {
    this.decoratedFactory = decoratedFactory
  }

  /**
   * Synchronous call to clones the repository using the SSH key provided
   * by the [.privateKeyProvider].
   */
  override suspend fun cloneRepo(
    urlOfRepoToClone: String,
    pathWhereToClone: String,
  ): LocalRepo {
    try {
      val git = clone(pathWhereToClone, urlOfRepoToClone)

      return build(git)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      throw AsgardGitException(
        "Failed to clone repo",
        e,
        Val(urlOfRepoToClone, ValType.GIT_REPO_URL, "urlOfRepoToClone"),
        Val(pathWhereToClone, ValType.FILE_PATH_STRING, "pathWhereToClone"),
      )
    }
  }

  override suspend fun initializeRepo(dirToInitializeAsRepo: Directory): LocalRepo {
    try {
      return initializeRepoImpl(dirToInitializeAsRepo)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      throw AsgardGitException(
        "Failed to initialize repo",
        e,
        Val(dirToInitializeAsRepo.absoluteNormalizedPathStr, ValType.FILE_PATH_STRING, "dirToInitializeAsRepo"),
      )
    }
  }

  private suspend fun initializeRepoImpl(dirToInitializeAsRepo: Directory): LocalRepoCoRoutineDecorator {
    val git =
      Git
        .init()
        .setDirectory(File(dirToInitializeAsRepo.absoluteNormalizedPathStr))
        .call()

    out.log(
      LogLevel.INFO,
      "Initialized repository",
      Val(dirToInitializeAsRepo.absoluteNormalizedPathStr, ValType.FILE_PATH_STRING, "whereItWasInitialized"),
    )

    return build(git)
  }

  private suspend fun clone(
    pathWhereToClone: String,
    urlOfRepoToClone: String,
  ): Git {
    val localFinalDestinationDirectory = File(pathWhereToClone)
    val cloneCommand =
      Git
        .cloneRepository()
        .setDirectory(localFinalDestinationDirectory)
        .setURI(urlOfRepoToClone)

    if (isValidRemoteSshUrl(urlOfRepoToClone)) {
      transportConfigCallbackSetter.setTransportConfigCallback(cloneCommand)
    }

    val git = cloneCommand.call()

    out.log(
      LogLevel.INFO,
      "Cloned repository",
      Val(urlOfRepoToClone, ValType.GIT_REPO_URL),
      Val(pathWhereToClone, ValType.FILE_PATH_STRING, "whereItWasClonedTo"),
    )

    return git
  }

  private fun isValidRemoteSshUrl(sshUrlOfRepoToClone: String): Boolean =
    isSshUrlSyntax(sshUrlOfRepoToClone) || isScpUrlSyntax(sshUrlOfRepoToClone)

  private fun isSshUrlSyntax(sshUrlOfRepoToClone: String): Boolean = sshUrlOfRepoToClone.startsWith("ssh://")

  private fun isScpUrlSyntax(sshUrlOfRepoToClone: String): Boolean = sshUrlOfRepoToClone.startsWith("git@")

  override suspend fun openLocalRepo(filePath: String): LocalRepo {
    try {
      return openLocalRepoImpl(filePath)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      when (e) {
        is AsgardBaseException -> {
          throw e
        }

        else -> {
          throw AsgardGitException(
            "Failed to open local repo",
            e,
            Val(filePath, ValType.FILE_PATH_STRING, "filePath"),
          )
        }
      }
    }
  }

  private fun openLocalRepoImpl(filePath: String): LocalRepoCoRoutineDecorator {
    val file = File(filePath)

    verify(file.exists()) {
      MessageWithValues(
        "File does not exist",
        Val(filePath, ValType.FILE_PATH_STRING, "filePathThatDoesNotExist"),
      )
    }

    val git = Git.open(file)

    return build(git)
  }

  override suspend fun openLocalRepo(dir: Directory): LocalRepo = openLocalRepo(dir.absoluteNormalizedPathStr)

  private fun build(git: Git): LocalRepoCoRoutineDecorator {
    val undecorated =
      LocalRepoJGitSync(
        git,
        transportConfigCallbackSetter,
        outFactory,
        // Notice we aren't using 'this'. But rather passing the decorated factory instance.
        decoratedFactory!!,
        gitConflictResolver,
      )

    return decorate(undecorated)
  }

  override fun decorate(undecorated: LocalRepo) =
    LocalRepoCoRoutineDecorator(
      LocalRepoWrapExceptionDecorator(
        undecorated,
      ),
      dispatcherProvider,
    )
}
