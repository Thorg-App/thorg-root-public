package com.asgard.git.internal.localrepo

import com.asgard.core.testTools.out.CommonTestFactory
import com.asgard.git.AsgardGitFactory
import com.asgard.git.LocalRepoFactory
import com.asgard.git.NoOpGitConflictResolver
import com.asgard.git.internal.ThorgTestKeyProvider

fun localRepoTestFactory(): LocalRepoFactory =
  AsgardGitFactory.standard().localRepoFactory(
    ThorgTestKeyProvider(),
    CommonTestFactory.outFactory(),
    NoOpGitConflictResolver(),
  )
