package com.asgard.git.internal

import com.asgard.core.coroutines.DispatcherProvider
import com.asgard.core.file.Directory
import com.asgard.git.LocalRepo
import com.asgard.git.LocalRepoFactory
import kotlinx.coroutines.withContext

class LocalRepoFactoryCoRoutineDecorator(
  private val localRepoFactory: LocalRepoFactory,
  private val dispatcherProvider: DispatcherProvider,
) : LocalRepoFactory {
  override suspend fun cloneRepo(
    urlOfRepoToClone: String,
    pathWhereToClone: String,
  ): LocalRepo =
    withContext(dispatcherProvider.io()) {
      localRepoFactory.cloneRepo(urlOfRepoToClone, pathWhereToClone)
    }

  override suspend fun initializeRepo(dirToInitializeAsRepo: Directory): LocalRepo =
    withContext(dispatcherProvider.io()) {
      localRepoFactory.initializeRepo(dirToInitializeAsRepo)
    }

  override suspend fun openLocalRepo(filePath: String): LocalRepo =
    withContext(dispatcherProvider.io()) {
      localRepoFactory.openLocalRepo(filePath)
    }

  override suspend fun openLocalRepo(dir: Directory): LocalRepo =
    withContext(dispatcherProvider.io()) {
      localRepoFactory.openLocalRepo(dir)
    }

  override fun setDecoratedFactory(decoratedFactory: LocalRepoFactory) {
    localRepoFactory.setDecoratedFactory(decoratedFactory)
  }

  override fun decorate(undecorated: LocalRepo): LocalRepo = localRepoFactory.decorate(undecorated)
}
