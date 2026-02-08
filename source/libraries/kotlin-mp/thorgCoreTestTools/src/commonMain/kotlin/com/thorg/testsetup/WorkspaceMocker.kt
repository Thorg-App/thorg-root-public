package com.thorg.testsetup

import com.asgard.test.mock.Mocker
import com.asgard.test.mock.Mocker.Companion.mock
import com.thorg.core.data.Workspace
import com.thorg.core.data.core.Vault

class WorkspaceMocker {
  companion object {
    fun mockWorkspace(vaults: List<Vault> = emptyList()): Workspace {
      val mockWorkspace = mock<Workspace>(relaxed = true)
      Mocker.coEvery { mockWorkspace.getVaults() } returns vaults
      return mockWorkspace
    }
  }
}
