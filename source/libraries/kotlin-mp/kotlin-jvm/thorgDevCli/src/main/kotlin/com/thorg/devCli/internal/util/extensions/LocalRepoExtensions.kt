package com.thorg.devCli.internal.util.extensions

import com.asgard.git.LocalRepo

suspend fun LocalRepo.diffOriginMasterToHEAD() =
  this.getDiffBetweenRevisions(
    "origin/master",
    "HEAD",
  )
