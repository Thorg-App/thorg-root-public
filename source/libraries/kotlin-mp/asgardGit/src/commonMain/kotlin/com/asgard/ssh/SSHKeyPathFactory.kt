package com.asgard.ssh

import com.asgard.core.file.FilePath
import com.asgard.core.file.encrypt.EncryptedReadWriter

interface SSHKeyPathFactory {
  fun createSSHKeyPathProvider(
    privateKeyPath: FilePath,
    encryptedReadWriter: EncryptedReadWriter,
  ): EncryptedKeyContentProvider

  fun createSSHKeyPathProvider(): EncryptedKeyContentProvider
}
