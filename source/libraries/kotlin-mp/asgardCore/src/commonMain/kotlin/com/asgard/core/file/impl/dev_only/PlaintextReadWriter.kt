package com.asgard.core.file.impl.dev_only

import com.asgard.core.file.File
import com.asgard.core.file.encrypt.EncryptedReadWriter

/**
 * [EncryptedReadWriter] implementation that does not actually encrypt anything.
 */
class PlaintextReadWriter : EncryptedReadWriter {
  override fun readEncryptedFile(file: File): String = file.readText()

  override fun overwriteEncryptedFile(
    file: File,
    plaintextContent: String,
  ) {
    file.writeText(plaintextContent)
  }
}
