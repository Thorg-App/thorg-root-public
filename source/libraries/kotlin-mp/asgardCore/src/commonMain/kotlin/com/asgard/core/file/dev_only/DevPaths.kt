package com.asgard.core.file.dev_only

import com.asgard.core.file.FilePath
import com.asgard.core.file.impl.filePath
import com.asgard.core.util.system

/** Paths to be used during development. */
class DevPaths {
  companion object {
    fun home(): FilePath = filePath(system().getPropertyOrThrow("user.home"))

    fun sshPrivateKey(): FilePath = filePath("${home().absoluteNormalizedPathStr}/.ssh/id_ed25519")

    fun sshPublicKey(): FilePath = filePath("${home().absoluteNormalizedPathStr}/.ssh/id_ed25519.pub")
  }
}
