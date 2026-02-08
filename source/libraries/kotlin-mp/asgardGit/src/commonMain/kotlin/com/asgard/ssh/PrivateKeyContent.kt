package com.asgard.ssh

import com.asgard.core.data.value.MessageWithValues
import com.asgard.core.file.File
import com.asgard.core.file.encrypt.EncryptedReadWriter
import com.asgard.core.util.verify

class PrivateKeyContent(
  val keyString: String,
) {
  companion object {
    fun basicContentCheck(privateKeyContent: String) {
      verify(!privateKeyContent.startsWith("/")) {
        MessageWithValues("Your private key content looks like a file path.")
      }
    }

    fun fromFile(
      file: File,
      encryptedReadWriter: EncryptedReadWriter,
    ): PrivateKeyContent = PrivateKeyContent(encryptedReadWriter.readEncryptedFile(file))
  }

  init {
    basicContentCheck(keyString)
  }
}
