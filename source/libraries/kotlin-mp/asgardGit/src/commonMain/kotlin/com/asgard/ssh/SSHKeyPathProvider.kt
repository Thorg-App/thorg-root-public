package com.asgard.ssh

import com.asgard.core.file.File
import com.asgard.core.file.FilePath
import com.asgard.core.file.encrypt.EncryptedReadWriter

class SSHKeyPathProvider(
  private val privateKeyPath: FilePath,
  override val encryptedReadWriter: EncryptedReadWriter,
) : EncryptedKeyContentProvider {
  override val privateKeyContent: PrivateKeyContent
    get() {
      return PrivateKeyContent.fromFile(getPrivateKeyFile(), encryptedReadWriter)
    }

  override fun getPrivateKeyFile(): File = privateKeyPath.toFile()
}
