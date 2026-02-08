package com.asgard.ssh

import com.asgard.core.file.File
import com.asgard.core.file.dev_only.DevPaths
import com.asgard.core.file.encrypt.EncryptedReadWriter
import com.asgard.core.file.impl.dev_only.PlaintextReadWriter

class NonMobileDefaultSSHKeyKeyPathProvider : EncryptedKeyContentProvider {
  override val encryptedReadWriter: EncryptedReadWriter = PlaintextReadWriter()

  override fun getPrivateKeyFile(): File {
    val file = DevPaths.sshPrivateKey().toFile()

    file.verifyExists()

    return file
  }
}
