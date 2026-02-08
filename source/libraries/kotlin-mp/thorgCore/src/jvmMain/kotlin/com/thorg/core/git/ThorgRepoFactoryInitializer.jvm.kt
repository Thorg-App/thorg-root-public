package com.thorg.core.git

import com.asgard.core.out.OutFactory
import com.asgard.git.AsgardGitFactory
import com.asgard.git.LocalRepoFactory
import com.asgard.git.internal.TransportConfigCallbackSetter
import com.thorg.core.git.conflict.ThorgGitNoteConflictResolver

class ThorgRepoFactoryInitializerImpl(
  private val transportConfigCallbackSetter: TransportConfigCallbackSetter,
  private val thorgGitNoteConflictResolver: ThorgGitNoteConflictResolver,
  private val outFactory: OutFactory,
) : ThorgRepoFactoryInitializer {
  override fun initializeFactory(): LocalRepoFactory =
    AsgardGitFactory.standard().localRepoFactory(
      transportConfigCallbackSetter,
      outFactory,
      thorgGitNoteConflictResolver,
    )
}
