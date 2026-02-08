package com.thorg.core.kernel.impl

import com.thorg.core.kernel.internalApi.KernelInternalAPI
import com.thorg.core.kernel.internalApi.NoteInternalAPI
import com.thorg.core.kernel.internalApi.SyncInternalAPI
import com.thorg.core.kernel.internalApi.VaultInternalAPI
import com.thorg.core.kernel.internalApi.vsc.VSCInternalAPI

class KernelInternalAPIImpl(
  override val note: NoteInternalAPI,
  override val vault: VaultInternalAPI,
  override val sync: SyncInternalAPI,
  override val vsc: VSCInternalAPI,
) : KernelInternalAPI
