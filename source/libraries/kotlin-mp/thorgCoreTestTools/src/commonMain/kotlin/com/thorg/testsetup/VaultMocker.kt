package com.thorg.testsetup

import com.asgard.AsgardEnvironment
import com.asgard.core.file.directory
import com.asgard.core.file.impl.filePath
import com.asgard.test.mock.Mocker
import com.asgard.test.mock.Mocker.Companion.mock
import com.thorg.core.data.core.Vault

class VaultMocker {
  companion object {
    fun mockVault(name: String = "vault-1"): Vault {
      val mockVault = mock<Vault>()
      Mocker.every { mockVault.name } returns name
      val mockVaultPath = filePath(AsgardEnvironment.filePathRoots.tmpDirRoot, "mockVault")
      Mocker.every { mockVault.directory } returns directory(mockVaultPath)
      return mockVault
    }

    fun mockVaultForPath(
      path: String = filePath(AsgardEnvironment.filePathRoots.tmpDirRoot, "mockVault").absoluteNormalizedPathStr,
    ): Vault {
      val mockVault = mock<Vault>()
      val vaultPath = filePath(path)
      Mocker.every { mockVault.name } returns vaultPath.name
      Mocker.every { mockVault.directory } returns directory(vaultPath)
      return mockVault
    }
  }
}
