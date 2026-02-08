package com.thorg.core.git

import com.asgard.core.file.Directory
import com.asgard.core.out.OutFactory
import com.asgard.git.LocalRepo
import java.time.Clock

private suspend fun recursivelyOperateOnSubmodules(
  currRepo: LocalRepo,
  operation: suspend (LocalRepo) -> Unit,
) {
  currRepo.submodules().forEach {
    recursivelyOperateOnSubmodules(it, operation)
  }

  // Take note that we are performing recursive operation bottom up when
  // dealing with submodules instead of top down.
  operation(currRepo)
}

/**
 * [ThorgLocalRepo](thorg://notes/tav0p5pwmxy6fzj2wo1wtqk)
 *
 * Initialized by [[ThorgLocalRepoFactoryImpl]]
 * */
// [ThorgLocalRepo](thorg://notes/tav0p5pwmxy6fzj2wo1wtqk)
class ThorgLocalRepoImpl(
  outFactory: OutFactory,
  private val localRepo: LocalRepo,
) : ThorgLocalRepo {
  private val out = outFactory.getOutForClass(ThorgLocalRepoImpl::class)

  override val directory: Directory
    get() = localRepo.asDirectory()

  override suspend fun addAllAndCommit(): ThorgLocalRepo {
    recursivelyOperateOnSubmodules(
      localRepo,
    ) {
      it.addAllToStaging()

      it.commitChanges("Automated thorg commit at ${Clock.systemDefaultZone().instant()}")
    }

    return this
  }

  override suspend fun pushMergeToMainTip(): ThorgLocalRepo {
    recursivelyOperateOnSubmodules(
      localRepo,
    ) {
      it.pushCurrentBranchToOriginRemote()
    }

    return this
  }

  override suspend fun checkoutThorgMainAndMoveItTowardsMainTip() {
//        recursivelyOperateOnSubmodules(localRepo, {
//            // TODO: handle the case of this branch already existing rather
//            //  than creating a new one.
//            it.createAndCheckoutNewBranch("thorg-main")
//        })

    // TODO: move it towards main tip test case & implementation.
  }

  override fun toString(): String = localRepo.toString()

  override val asgardLocalRepo: LocalRepo
    get() = localRepo
}
