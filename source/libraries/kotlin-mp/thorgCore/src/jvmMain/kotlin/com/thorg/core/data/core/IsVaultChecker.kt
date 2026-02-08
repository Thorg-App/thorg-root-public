package com.thorg.core.data.core

import com.asgard.core.file.FilePath
import com.thorg.core.data.Workspace

/**
 * Responsibility: answers whether given directory is
 * currently deemed as valid vault. */
interface IsVaultChecker {
  suspend fun isValidVault(directoryPath: FilePath?): Boolean
}

class IsVaultCheckerImpl(
  private val workspace: Workspace,
) : IsVaultChecker {
  override suspend fun isValidVault(directoryPath: FilePath?): Boolean {
    if (directoryPath == null) {
      return false
    }

    return workspace.getVaults().any { it.directory.path == directoryPath }
  }
}
