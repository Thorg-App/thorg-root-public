package com.asgard.git.internal.localrepo

import com.asgard.git.LocalRepo
import io.kotest.matchers.shouldBe

suspend fun LocalRepo.verifyStatusIsClean() {
  this.status().isClean shouldBe true
}

suspend fun LocalRepo.verifyStatusIsDirty() {
  this.status().isClean shouldBe false
}
