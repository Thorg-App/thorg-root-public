package com.asgard.ssh.impl

import com.asgard.core.file.File
import com.asgard.core.file.encrypt.EncryptedReadWriter
import com.asgard.ssh.IHavePrivateKeyContent
import com.asgard.ssh.PrivateKeyWriter

class PrivateKeyWriterImpl(
  private val encryptedReadWriter: EncryptedReadWriter,
) : PrivateKeyWriter {
  override fun writePrivateKey(
    keyContentProvider: IHavePrivateKeyContent,
    privateKeyFile: File,
  ) {
    encryptedReadWriter.overwriteEncryptedFile(privateKeyFile, keyContentProvider.privateKeyContent.keyString)
  }
}
