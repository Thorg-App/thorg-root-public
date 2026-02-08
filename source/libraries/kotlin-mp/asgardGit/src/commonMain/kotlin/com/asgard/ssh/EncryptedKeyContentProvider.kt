package com.asgard.ssh

import com.asgard.core.file.File
import com.asgard.core.file.encrypt.EncryptedReadWriter

interface EncryptedKeyContentProvider : IHavePrivateKeyContent {
  /** Reader capable of decrypting the private key file. */
  val encryptedReadWriter: EncryptedReadWriter

  fun getPrivateKeyFile(): File

  override val privateKeyContent: PrivateKeyContent
    get() {
      return PrivateKeyContent.fromFile(getPrivateKeyFile(), encryptedReadWriter)
    }
}
