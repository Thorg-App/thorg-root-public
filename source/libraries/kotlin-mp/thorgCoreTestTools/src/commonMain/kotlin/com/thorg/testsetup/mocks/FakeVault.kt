package com.thorg.testsetup.mocks

import com.asgard.AsgardEnvironment
import com.asgard.core.file.Directory
import com.asgard.core.file.File
import com.asgard.core.file.directory
import com.asgard.core.file.impl.filePath
import com.asgard.core.thorgSpecific.data.ThorgDocNoteId
import com.thorg.core.data.core.Vault

class FakeVault(
  override val name: String = "mock-vault-1",
  override val directory: Directory = directory(filePath(AsgardEnvironment.filePathRoots.tmpDirRoot, "mockVault")),
) : Vault {
  override val rootNoteFile: File
    get() = TODO("Not yet implemented")
  override val nameLowercase: String = name.lowercase()

  override fun noteCandidateFiles(): List<File> = emptyList()

  override val docId: ThorgDocNoteId
    get() = ThorgDocNoteId.NoteDoc

  override fun toJson(): String =
    """
    {
      "name": "$name",
      "directory": "${directory.absoluteNormalizedPathStr}"
    }
    """.trimIndent()
}
