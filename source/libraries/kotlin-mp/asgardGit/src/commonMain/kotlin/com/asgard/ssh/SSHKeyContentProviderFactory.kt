package com.asgard.ssh

import com.asgard.core.file.FilePath
import com.asgard.core.file.encrypt.EncryptedReadWriter

interface SSHKeyContentProviderFactory {
  fun createSSHKeyContentProvider(
    privateKeyPath: FilePath,
    encryptedReadWriter: EncryptedReadWriter,
  ): EncryptedKeyContentProvider

  fun createSSHKeyContentProvider(): EncryptedKeyContentProvider
}
