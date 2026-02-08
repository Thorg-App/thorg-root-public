package com.asgard.ssh.impl

import com.asgard.core.file.FilePath
import com.asgard.core.file.encrypt.EncryptedReadWriter
import com.asgard.ssh.EncryptedKeyContentProvider
import com.asgard.ssh.NonMobileDefaultSSHKeyKeyPathProvider
import com.asgard.ssh.SSHKeyPathFactory
import com.asgard.ssh.SSHKeyPathProvider

class SSHKeyPathFactoryImpl : SSHKeyPathFactory {
  override fun createSSHKeyPathProvider(
    privateKeyPath: FilePath,
    encryptedReadWriter: EncryptedReadWriter,
  ): EncryptedKeyContentProvider = SSHKeyPathProvider(privateKeyPath, encryptedReadWriter)

  override fun createSSHKeyPathProvider(): EncryptedKeyContentProvider = NonMobileDefaultSSHKeyKeyPathProvider()
}
