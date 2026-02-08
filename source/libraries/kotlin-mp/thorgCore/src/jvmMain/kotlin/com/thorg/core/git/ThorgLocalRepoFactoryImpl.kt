package com.thorg.core.git

import com.asgard.core.file.FilePath
import com.asgard.core.out.OutFactory
import com.asgard.git.AsgardGitFactory
import com.asgard.git.GitConflictResolver
import com.asgard.git.internal.LocalRepoFactoryCoRoutineDecorator
import com.asgard.git.internal.SshTransportConfigCallback
import com.asgard.git.internal.TransportConfigCallbackSetterImpl
import com.asgard.ssh.IHavePrivateKeyContent

class ThorgLocalRepoFactoryImpl(
  private val outFactory: OutFactory,
  private val localRepoFactory: LocalRepoFactoryCoRoutineDecorator,
) : ThorgLocalRepoFactory {
  companion object {
    fun standard(
      outFactory: OutFactory,
      iHavePrivateKey: IHavePrivateKeyContent,
      gitConflictResolver: GitConflictResolver,
    ): ThorgLocalRepoFactory {
      val transportConfigCallbackSetter =
        TransportConfigCallbackSetterImpl(SshTransportConfigCallback(iHavePrivateKey, outFactory))

      val localRepoFactory =
        AsgardGitFactory.standard().localRepoFactory(
          transportConfigCallbackSetter,
          outFactory,
          gitConflictResolver,
        )

      return ThorgLocalRepoFactoryImpl(outFactory, localRepoFactory)
    }
  }

  override suspend fun cloneAndInitThorgLocalRepo(
    sshUrlOfRepoToClone: String,
    pathWhereToClone: FilePath,
  ): ThorgLocalRepo {
    val asgardLocalRepo =
      localRepoFactory.cloneRepo(
        sshUrlOfRepoToClone,
        pathWhereToClone.absoluteNormalizedPathStr,
      )

    asgardLocalRepo.initAndUpdateSubmodulesRecursively()

    val thorgLocalRepo = ThorgLocalRepoImpl(outFactory, asgardLocalRepo)

    thorgLocalRepo.checkoutThorgMainAndMoveItTowardsMainTip()

    return thorgLocalRepo
  }
}
