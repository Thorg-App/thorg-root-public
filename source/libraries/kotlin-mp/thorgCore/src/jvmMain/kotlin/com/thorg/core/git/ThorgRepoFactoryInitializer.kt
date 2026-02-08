package com.thorg.core.git

import com.asgard.git.LocalRepoFactory

interface ThorgRepoFactoryInitializer {
  fun initializeFactory(): LocalRepoFactory
}
