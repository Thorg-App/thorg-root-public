package com.asgard.git

import com.asgard.core.out.OutFactory
import com.asgard.git.internal.GitUserSettingsJGitImpl

actual fun createGitUserSettings(outFactory: OutFactory): GitUserSettings =
  GitUserSettingsJGitImpl(
    outFactory.getOutForClass(GitUserSettingsJGitImpl::class),
  )
