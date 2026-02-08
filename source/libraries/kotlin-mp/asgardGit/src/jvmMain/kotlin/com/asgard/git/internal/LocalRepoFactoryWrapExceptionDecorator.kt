package com.asgard.git.internal

import com.asgard.core.data.value.Val
import com.asgard.core.data.value.ValType
import com.asgard.core.exception.base.AsgardBaseException
import com.asgard.core.file.Directory
import com.asgard.git.LocalRepo
import com.asgard.git.LocalRepoFactory
import com.asgard.git.exception.AsgardGitException
import kotlinx.coroutines.CancellationException

class LocalRepoFactoryWrapExceptionDecorator(
  private val localRepoFactory: LocalRepoFactory,
) : LocalRepoFactory {
  override suspend fun cloneRepo(
    urlOfRepoToClone: String,
    pathWhereToClone: String,
  ): LocalRepo {
    try {
      return localRepoFactory.cloneRepo(urlOfRepoToClone, pathWhereToClone)
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw AsgardGitException(
        "Failed to clone repository",
        exc,
        Val(urlOfRepoToClone, ValType.GIT_REPO_URL),
        Val(pathWhereToClone, ValType.FILE_NAME, "path_where_to_clone"),
      )
    }
  }

  override suspend fun initializeRepo(dirToInitializeAsRepo: Directory): LocalRepo {
    try {
      return localRepoFactory.initializeRepo(dirToInitializeAsRepo)
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw AsgardGitException(
        "Failed to initialize repository",
        exc,
        Val(
          dirToInitializeAsRepo.absoluteNormalizedPathStr,
          ValType.FILE_PATH_STRING,
          "dir_to_initialize_as_repo",
        ),
      )
    }
  }

  override suspend fun openLocalRepo(filePath: String): LocalRepo {
    try {
      return localRepoFactory.openLocalRepo(filePath)
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw AsgardGitException(
        "Failed to open local repo at path",
        exc,
        Val(filePath, ValType.FILE_NAME, "local_repo_path"),
      )
    }
  }

  override suspend fun openLocalRepo(dir: Directory): LocalRepo {
    try {
      return localRepoFactory.openLocalRepo(dir)
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw AsgardGitException(
        "Failed to open local repo at path",
        exc,
        Val(dir.absoluteNormalizedPathStr, ValType.FILE_NAME, "local_repo_path"),
      )
    }
  }

  override fun setDecoratedFactory(decoratedFactory: LocalRepoFactory) {
    localRepoFactory.setDecoratedFactory(decoratedFactory)
  }

  override fun decorate(undecorated: LocalRepo): LocalRepo {
    try {
      return localRepoFactory.decorate(undecorated)
    } catch (e: CancellationException) {
      throw e
    } catch (exc: Exception) {
      throw AsgardBaseException(
        "Failed to decorate local repo",
        exc,
        Val(
          undecorated.absolutePathToRepoRoot(),
          ValType.FILE_PATH_STRING,
          "undecorated_local_repo",
        ),
      )
    }
  }
}
