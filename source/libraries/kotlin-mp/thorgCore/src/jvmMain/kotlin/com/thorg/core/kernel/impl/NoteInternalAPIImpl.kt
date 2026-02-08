package com.thorg.core.kernel.impl

import com.thorg.core.kernel.internalApi.NoteCreationAPI
import com.thorg.core.kernel.internalApi.NoteInternalAPI

class NoteInternalAPIImpl(
  override val creation: NoteCreationAPI,
) : NoteInternalAPI
